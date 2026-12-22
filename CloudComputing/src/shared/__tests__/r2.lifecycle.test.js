const mockSend = jest.fn();

jest.mock('@aws-sdk/client-s3', () => {
  class Command {
    constructor(input) {
      this.input = input;
    }
  }
  return {
    S3Client: jest.fn(() => ({ send: mockSend })),
    PutObjectCommand: Command,
    GetObjectCommand: Command,
    HeadObjectCommand: Command,
    DeleteObjectCommand: Command,
    DeleteObjectsCommand: Command,
    ListObjectsV2Command: Command,
  };
});

jest.mock('@aws-sdk/s3-request-presigner', () => ({ getSignedUrl: jest.fn() }));

process.env.R2_ACCOUNT_ID = 'test-account';
process.env.R2_ACCESS_KEY_ID = 'test-key';
process.env.R2_SECRET_ACCESS_KEY = 'test-secret';
process.env.R2_BUCKET_PUBLIC = 'test-bucket';
process.env.R2_BUCKET_PRIVATE = 'test-private-bucket';
process.env.R2_PUBLIC_BASE_URL = 'https://media.example.com';

const { getSignedUrl } = require('@aws-sdk/s3-request-presigner');
const r2 = require('../r2');

const USER_ID = '00000000-0000-4000-8000-000000000009';
const key = `scans/${USER_ID}/abc.jpg`;

beforeEach(() => {
  mockSend.mockReset();
  mockSend.mockResolvedValue({});
  getSignedUrl.mockReset();
});

describe('verifyUpload lifecycle', () => {
  test('objek valid → metadata tanpa delete', async () => {
    mockSend
      .mockResolvedValueOnce({ ContentLength: 4, ContentType: 'image/jpeg' })
      .mockResolvedValueOnce({ Body: { transformToByteArray: async () => Buffer.from([0xFF, 0xD8, 0xFF, 0xE0]) } });

    const result = await r2.verifyUpload(key);

    expect(result).toEqual({ purpose: 'scan', userId: USER_ID, filename: 'abc', ext: 'jpg', size: 4, contentType: 'image/jpeg' });
    expect(mockSend).toHaveBeenCalledTimes(2);
  });

  test('ukuran melebihi batas → INVALID_UPLOAD dan objek dihapus', async () => {
    mockSend.mockResolvedValueOnce({ ContentLength: 16 * 1024 * 1024, ContentType: 'image/jpeg' });

    await expect(r2.verifyUpload(key)).rejects.toMatchObject({ code: 'INVALID_UPLOAD' });
    expect(mockSend).toHaveBeenCalledTimes(2);
    expect(mockSend.mock.calls[1][0].input).toEqual({ Bucket: 'test-private-bucket', Key: key });
  });

  test('magic bytes tidak cocok → INVALID_UPLOAD dan objek dihapus', async () => {
    mockSend
      .mockResolvedValueOnce({ ContentLength: 4, ContentType: 'image/jpeg' })
      .mockResolvedValueOnce({ Body: { transformToByteArray: async () => Buffer.from('<html>') } });

    await expect(r2.verifyUpload(key)).rejects.toMatchObject({ code: 'INVALID_UPLOAD' });
    expect(mockSend).toHaveBeenCalledTimes(3);
    expect(mockSend.mock.calls[2][0].input).toEqual({ Bucket: 'test-private-bucket', Key: key });
  });
});

describe('presignUpload', () => {
  test('scan memakai bucket privat', async () => {
    getSignedUrl.mockResolvedValue('https://upload.example/signed');

    const result = await r2.presignUpload({ purpose: 'scan', contentType: 'image/jpeg', size: 1024, userId: USER_ID });

    expect(result.key).toMatch(new RegExp(`^scans/${USER_ID}/[0-9a-f-]{36}\\.jpg$`));
    expect(getSignedUrl.mock.calls[0][1].input).toEqual(expect.objectContaining({
      Bucket: 'test-private-bucket',
      ContentLength: 1024,
      ContentType: 'image/jpeg',
    }));
  });

  test('menolak size tidak valid atau melebihi batas purpose', async () => {
    await expect(r2.presignUpload({ purpose: 'scan', contentType: 'image/jpeg', userId: USER_ID })).rejects.toThrow('Invalid upload size');
    await expect(r2.presignUpload({ purpose: 'scan', contentType: 'image/jpeg', size: 0, userId: USER_ID })).rejects.toThrow('Invalid upload size');
    await expect(r2.presignUpload({ purpose: 'scan', contentType: 'image/jpeg', size: 50 * 1024 * 1024, userId: USER_ID })).rejects.toThrow('Invalid upload size');
    expect(getSignedUrl).not.toHaveBeenCalled();
  });
});

describe('deleteKeys', () => {
  test('memecah lebih dari 1000 key menjadi batch', async () => {
    const keys = Array.from({ length: 1001 }, (_, index) => `posts/${USER_ID}/${index}.jpg`);

    const deleted = await r2.deleteKeys(keys);

    expect(deleted).toBe(1001);
    expect(mockSend).toHaveBeenCalledTimes(2);
    expect(mockSend.mock.calls[0][0].input.Delete.Objects).toHaveLength(1000);
    expect(mockSend.mock.calls[1][0].input.Delete.Objects).toHaveLength(1);
  });

  test('memisahkan key scan ke bucket privat', async () => {
    await r2.deleteKeys([`posts/${USER_ID}/a.jpg`, `scans/${USER_ID}/b.jpg`]);

    expect(mockSend).toHaveBeenCalledTimes(2);
    expect(mockSend.mock.calls[0][0].input.Bucket).toBe('test-bucket');
    expect(mockSend.mock.calls[1][0].input.Bucket).toBe('test-private-bucket');
  });
});

describe('deleteUserObjects', () => {
  test('userId tidak valid → 0 tanpa request', async () => {
    expect(await r2.deleteUserObjects('abc')).toBe(0);
    expect(mockSend).not.toHaveBeenCalled();
  });

  test('menghapus ketiga prefix milik user', async () => {
    mockSend.mockImplementation(async (command) => {
      if (command.input.Prefix) {
        return { Contents: [{ Key: `${command.input.Prefix}a.jpg` }], IsTruncated: false };
      }
      return {};
    });

    const deleted = await r2.deleteUserObjects(USER_ID);

    expect(deleted).toBe(3);
    expect(mockSend).toHaveBeenCalledTimes(6);
  });
});
