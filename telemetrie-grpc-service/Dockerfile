FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
# Generation du code gRPC a partir du .proto
RUN python -m grpc_tools.protoc -I proto --python_out=. --grpc_python_out=. proto/telemetrie.proto
EXPOSE 50051 8084
CMD ["python", "main.py"]
