# Ifishy Machine Learning — Offline TFLite

Klasifikasi penyakit ikan Ifishy disiapkan untuk berjalan **offline di Android** menggunakan TensorFlow Lite.
API inference terpisah (FastAPI / Cloud Run) sudah dihapus dari repo; model `.tflite` hasil export
siap dibundel sebagai asset aplikasi saat integrasi Android dikerjakan.

## Arsitektur

<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MachineLearning/ifishy%20machine%20learning%20architecture.png">

<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MachineLearning/ifishy%20transfer%20learning.png">

## Model

- Arsitektur: transfer learning **DenseNet201** (`include_top=False`) + head Dense 512/256/128 + Dropout 0.4 + softmax 7 kelas.
- Input: gambar RGB **224×224**, nilai piksel dinormalisasi `/255.0`.
- Dataset: [Freshwater Fish Disease Aquaculture in South Asia](https://www.kaggle.com/datasets/subirbiswas19/freshwater-fish-disease-aquaculture-in-south-asia).
- Notebook training: [`ifishy.ipynb`](ifishy.ipynb).
- File `.h5` tidak disimpan di repo; link unduhan ada di [`model/readme.md`](model/readme.md).

Urutan output model mengikuti `flow_from_directory` (nama folder diurutkan *case-sensitive*):

| Index | Folder dataset | Label aplikasi |
|---:|---|---|
| 0 | `Bacterial Red disease` | Penyakit Merah Bakteri |
| 1 | `Bacterial diseases - Aeromoniasis` | Penyakit Bakteri - Aeromoniasis (Infeksi Aeromonas) |
| 2 | `Bacterial gill disease` | Penyakit Insang Bakteri |
| 3 | `Fungal diseases Saprolegniasis` | Penyakit Jamur - Saprolegniasis (Infeksi Kapang Air) |
| 4 | `Healthy Fish` | Ikan Sehat |
| 5 | `Parasitic diseases` | Penyakit Parasit |
| 6 | `Viral diseases White tail disease` | Penyakit Virus - Penyakit Ekor Putih |

Label aplikasi di atas mengikuti urutan output model dan dipakai oleh classifier lokal Android
saat integrasi dikerjakan. Metadata penyakit (penyebab, rekomendasi pengobatan, validasi)
dipindahkan dari API lama ke aplikasi Android pada tahap integrasi tersebut.

## Export & evaluasi model

Gunakan Python **3.11** atau **3.12** (TensorFlow 2.17 belum mendukung Python 3.13+).

```bash
cd MachineLearning
python3.11 -m venv .venv
.venv/bin/pip install -r requirements-export.txt
```

1. Unduh `ifishy_disease_model.h5` ke `MachineLearning/model/` (lihat `model/readme.md`).
2. Evaluasi model Keras atau TFLite pada split `Test` dataset:

```bash
.venv/bin/python evaluate_model.py \
  --model model/ifishy_disease_model.h5 \
  --dataset /path/to/Freshwater\ Fish\ Disease\ Aquaculture\ in\ south\ asia
```

3. Export ke TFLite dengan *dynamic range quantization* (ukuran paling kecil, default):

```bash
.venv/bin/python export_tflite.py \
  --model model/ifishy_disease_model.h5 \
  --output model/ifishy_disease_model.tflite \
  --quantization dynamic
```

   Varian lain yang tersedia: `--quantization fp16` dan `--quantization fp32` (tanpa kuantisasi).

4. Evaluasi hasil TFLite dan bandingkan akurasinya dengan model Keras:

```bash
.venv/bin/python evaluate_model.py \
  --model model/ifishy_disease_model.tflite \
  --dataset /path/to/Freshwater\ Fish\ Disease\ Aquaculture\ in\ south\ asia
```

5. Saat integrasi Android dikerjakan, salin `model/ifishy_disease_model.tflite` ke
   `MobileDevelopment/Ifishy/app/src/main/assets/ifishy_disease_model.tflite`.
   File model tidak di-commit (lihat `.gitignore`).

## Rencana integrasi Android (belum diterapkan)

- Model: `app/src/main/assets/ifishy_disease_model.tflite` (tidak dikompresi di APK).
- Classifier lokal memakai TensorFlow Lite `Interpreter` dengan input `[1, 224, 224, 3]` float32.
- Preprocessing: decode bitmap (menghormati EXIF orientation), resize 224×224, RGB `/255.0`.
- Prediksi berjalan di luar main thread tanpa koneksi internet.
- `ScanActivity` (login) dan `ScanGuestActivity` (tamu) langsung menampilkan hasil scan tanpa menunggu API;
  sinkronisasi riwayat ke backend tetap dilakukan best-effort saat pengguna login dan online.

## Hasil evaluasi

Evaluasi pada split `Test` dataset (700 gambar, 100 per kelas, preprocessing RGB 224×224 `/255.0`):

| Model | Ukuran | Akurasi | Benar | Mean confidence |
|---|---:|---:|---:|---:|
| Keras `.h5` (FP32) | 223,05 MB | 97,43% | 682/700 | 99,48% |
| TFLite FP32 | 73,52 MB | 97,43% | 682/700 | 99,48% |
| TFLite FP16 | 36,90 MB | 97,43% | 682/700 | 99,48% |
| TFLite dynamic-range int8 | **19,34 MB** | **97,43%** | **682/700** | 99,42% |

Varian `dynamic` dipilih karena akurasinya identik dengan model Keras dan ukurannya paling kecil
(±19 MB) untuk dibundel di APK. Confusion matrix semua varian TFLite sama persis dengan model Keras;
seluruh prediksi memiliki confidence ≥ 40%, sehingga tidak ada gambar test yang jatuh ke ambang
"Ikan tidak terdeteksi". Urutan kelas terverifikasi konsisten dengan tabel di atas: 98/100 gambar
`Bacterial Red disease` diprediksi benar ke index 0 dan 94/100 gambar `Bacterial gill disease`
diprediksi benar ke index 2 (tidak ada label yang tertukar).

Laporan lengkap dapat dihasilkan ulang dengan `evaluate_model.py` (mencetak akurasi,
per-class recall, dan confusion matrix). File `.tflite` hasil export ada di
`model/ifishy_disease_model.tflite` secara lokal dan tidak di-commit ke Git.
