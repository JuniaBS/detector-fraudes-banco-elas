# Imagem da API do modelo de fraude (FastAPI) para o deploy.
# Construir:  docker build -t banco-elas-ml ml
FROM python:3.11-slim
WORKDIR /app
COPY api/requirements.txt api/requirements.txt
RUN pip install --no-cache-dir -r api/requirements.txt
COPY modelo_fraude.joblib colunas.joblib ./
COPY api/main.py api/main.py
EXPOSE 8000
CMD ["sh", "-c", "uvicorn main:app --app-dir api --host 0.0.0.0 --port ${PORT:-8000}"]
