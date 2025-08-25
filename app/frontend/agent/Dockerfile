FROM gcr.io/distroless/nodejs22-debian12

EXPOSE 3000

ENV PORT 3000
ENV HOSTNAME="0.0.0.0"

COPY public/           ./public
COPY .next/standalone  ./
COPY .next/static      ./.next/static


CMD node server.js