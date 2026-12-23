#!/usr/bin/env python3
"""Export the Ifishy fish disease classifier to TensorFlow Lite for offline Android use.

The model was trained with `ImageDataGenerator.flow_from_directory`, so its
output index order follows the case-sensitive sorted folder names of the
dataset:

    0 Bacterial Red disease
    1 Bacterial diseases - Aeromoniasis
    2 Bacterial gill disease
    3 Fungal diseases Saprolegniasis
    4 Healthy Fish
    5 Parasitic diseases
    6 Viral diseases White tail disease

App clients (such as the offline Android classifier) must use this exact order.
"""

import argparse
import hashlib
import os

import tensorflow as tf


def parse_args():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--model",
        default="model/ifishy_disease_model.h5",
        help="Path to the trained Keras .h5 model.",
    )
    parser.add_argument(
        "--output",
        default="model/ifishy_disease_model.tflite",
        help="Destination .tflite path.",
    )
    parser.add_argument(
        "--quantization",
        choices=("dynamic", "fp16", "fp32"),
        default="dynamic",
        help="dynamic = int8 weights + float32 activations (smallest), fp16 = float16 weights, fp32 = no quantization.",
    )
    return parser.parse_args()


def convert_model(model, quantization):
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    if quantization == "dynamic":
        converter.optimizations = [tf.lite.Optimize.DEFAULT]
    elif quantization == "fp16":
        converter.optimizations = [tf.lite.Optimize.DEFAULT]
        converter.target_spec.supported_types = [tf.float16]
    elif quantization != "fp32":
        raise ValueError(f"Unsupported quantization: {quantization}")
    return converter.convert()


def main():
    args = parse_args()
    print(f"Loading Keras model: {args.model}")
    model = tf.keras.models.load_model(args.model, compile=False)
    print(f"Input shape : {model.input_shape}")
    print(f"Output shape: {model.output_shape}")

    print(f"Converting to TFLite ({args.quantization})...")
    tflite_model = convert_model(model, args.quantization)

    output_dir = os.path.dirname(os.path.abspath(args.output))
    os.makedirs(output_dir, exist_ok=True)
    with open(args.output, "wb") as handle:
        handle.write(tflite_model)

    digest = hashlib.sha256(tflite_model).hexdigest()
    size_mb = len(tflite_model) / (1024 * 1024)
    print(f"Saved : {args.output}")
    print(f"Size  : {size_mb:.2f} MB ({len(tflite_model)} bytes)")
    print(f"SHA256: {digest}")

    # Smoke-test the exported model with a zero input.
    interpreter = tf.lite.Interpreter(model_path=args.output)
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]
    print(f"TFLite input : shape={input_details['shape'].tolist()} dtype={input_details['dtype'].__name__}")
    print(f"TFLite output: shape={output_details['shape'].tolist()} dtype={output_details['dtype'].__name__}")
    interpreter.set_tensor(input_details["index"], tf.zeros(input_details["shape"], dtype=input_details["dtype"]))
    interpreter.invoke()
    output = interpreter.get_tensor(output_details["index"])
    print(f"Smoke-test output shape: {output.shape}, probabilities sum: {float(output.sum()):.4f}")


if __name__ == "__main__":
    main()
