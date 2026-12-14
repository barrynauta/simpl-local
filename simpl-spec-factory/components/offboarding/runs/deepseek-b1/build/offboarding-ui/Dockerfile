FROM node@sha256:4e5e4d771c83a7427bf92fa7706b43a3bb0e0374ff2583319a4af2e46e05e694 AS build
WORKDIR /app
COPY package.json ./
RUN yarn install --non-interactive
COPY . .
RUN yarn build

FROM nginx@sha256:15306c4d74667b1bc983f3683fd35331b2eceb1325c860df6905b568b3a0ebbb
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/offboarding-ui/browser /usr/share/nginx/html
