#!/usr/bin/env python3
"""Evaluate the Ifishy Keras (.h5) or TFLite (.tflite) model on the test split.

Dataset layout (Kaggle: subirbiswas19/freshwater-fish-disease-aquaculture-in-south-asia):

    <dataset>/Test/<class folder>/<image files>

Class indices follow the case-sensitive sorted folder names, matching Keras
`flow_from_directory` during training.
"""

import argparse
import os

import numpy as np
from PIL import Image
import tensorflow as tf

IMAGE_EXTENSIONS = (".jpg", ".jpeg", ".png", ".bmp", ".webp")
IMAGE_SIZE = (224, 224)
RESAMPLE = {
    "nearest": Image.Resampling.NEAREST,
    "bilinear": Image.Resampling.BILINEAR,
    "bicubic": Image.Resampling.BICUBIC,
    "lanczos": Image.Resampling.LANCZOS,
}


def parse_args():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--model", required=True, help="Path to .h5 or .tflite model.")
    parser.add_argument("--dataset", required=True, help="Dataset root that contains the split folder.")
    parser.add_argument("--split", default="Test", help="Split folder name (default: Test).")
    parser.add_argument(
        "--interpolation",
        choices=tuple(RESAMPLE),
        default="nearest",
        help="Resize filter used before inference (default: nearest, matching Keras load_img).",
    )
    parser.add_argument(
        "--limit-per-class",
        type=int,
        default=0,
        help="Only evaluate N images per class (0 = all images).",
    )
    parser.add_argument("--batch-size", type=int, default=16)
    return parser.parse_args()


def load_image(path, resample):
    image = Image.open(path).convert("RGB")
    if image.size != IMAGE_SIZE:
        image = image.resize(IMAGE_SIZE, resample)
    return np.asarray(image, dtype=np.float32) / 255.0


def collect_samples(split_dir, limit_per_class):
    class_names = sorted(
        name for name in os.listdir(split_dir) if os.path.isdir(os.path.join(split_dir, name))
    )
    if not class_names:
        raise RuntimeError(f"No class folders found in {split_dir}")

    paths = []
    labels = []
    for class_index, class_name in enumerate(class_names):
        class_dir = os.path.join(split_dir, class_name)
        files = sorted(
            os.path.join(class_dir, name)
            for name in os.listdir(class_dir)
            if name.lower().endswith(IMAGE_EXTENSIONS)
        )
        if limit_per_class > 0:
            files = files[:limit_per_class]
        paths.extend(files)
        labels.extend([class_index] * len(files))
    return class_names, paths, np.asarray(labels, dtype=np.int32)


def predict_keras(model, images, batch_size):
    predictions = []
    for start in range(0, len(images), batch_size):
        batch = np.stack(images[start : start + batch_size], axis=0)
        predictions.append(model.predict(batch, verbose=0))
    return np.concatenate(predictions, axis=0)


def predict_tflite(model_path, images):
    interpreter = tf.lite.Interpreter(
        model_path=model_path,
        num_threads=max(1, os.cpu_count() or 1),
    )
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]
    if input_details["dtype"] != np.float32:
        raise RuntimeError(
            f"Expected float32 input for this export, got {input_details['dtype']}. "
            "Use dynamic/fp16/fp32 export instead of full-int8."
        )
    input_shape = input_details["shape"]
    if tuple(input_shape[1:]) != (*IMAGE_SIZE, 3):
        raise RuntimeError(f"Unexpected input shape: {input_shape}")

    predictions = []
    for image in images:
        interpreter.set_tensor(
            input_details["index"],
            image.reshape(input_shape).astype(np.float32),
        )
        interpreter.invoke()
        predictions.append(interpreter.get_tensor(output_details["index"]).reshape(-1).copy())
    return np.asarray(predictions, dtype=np.float32)


def main():
    args = parse_args()
    split_dir = os.path.join(args.dataset, args.split)
    class_names, paths, labels = collect_samples(split_dir, args.limit_per_class)
    print(f"Dataset: {split_dir}")
    print(f"Samples: {len(paths)} ({len(class_names)} classes)")
    for index, name in enumerate(class_names):
        print(f"  [{index}] {name}")

    resample = RESAMPLE[args.interpolation]
    print(f"Loading and resizing {len(paths)} images with {args.interpolation} filter...")
    images = [load_image(path, resample) for path in paths]

    if args.model.lower().endswith(".tflite"):
        print("Running TFLite inference...")
        probabilities = predict_tflite(args.model, images)
    else:
        print("Loading Keras model and running inference...")
        model = tf.keras.models.load_model(args.model, compile=False)
        probabilities = predict_keras(model, images, args.batch_size)

    predicted = np.argmax(probabilities, axis=1)
    confidences = np.max(probabilities, axis=1)
    accuracy = float(np.mean(predicted == labels))

    num_classes = len(class_names)
    confusion = np.zeros((num_classes, num_classes), dtype=np.int32)
    for true_label, predicted_label in zip(labels, predicted):
        confusion[true_label, predicted_label] += 1

    print("\n=== Result ===")
    print(f"Accuracy: {accuracy * 100:.2f}% ({int(np.sum(predicted == labels))}/{len(labels)})")
    print(f"Mean confidence: {confidences.mean() * 100:.2f}%")
    print(f"Predictions below 40% confidence: {int(np.sum(confidences < 0.4))}/{len(labels)}")
    print("\nPer-class recall:")
    for index, name in enumerate(class_names):
        total = int(confusion[index].sum())
        correct = int(confusion[index, index])
        recall = (correct / total * 100) if total else 0.0
        print(f"  [{index}] {name}: {correct}/{total} ({recall:.2f}%)")

    print("\nConfusion matrix (rows = actual, columns = predicted):")
    header = "      " + " ".join(f"{index:>4}" for index in range(num_classes))
    print(header)
    for index, name in enumerate(class_names):
        row = " ".join(f"{value:>4}" for value in confusion[index])
        print(f"  [{index}] {row}  {name}")


if __name__ == "__main__":
    main()
