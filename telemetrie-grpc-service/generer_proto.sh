#!/bin/sh
# Genere telemetrie_pb2.py et telemetrie_pb2_grpc.py a partir du contrat .proto
python -m grpc_tools.protoc -I proto --python_out=. --grpc_python_out=. proto/telemetrie.proto
