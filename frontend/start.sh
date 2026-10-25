docker build -t frontend-dev .

docker run --name frontend-dev --rm -it -p 4200:4200 -v "$PWD":/app -v /app/node_modules frontend-dev
