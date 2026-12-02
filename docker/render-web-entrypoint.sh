#!/bin/sh
set -eu

envsubst '${VITE_GOOGLE_CLIENT_ID}' \
  < /opt/runtime-config.js.template \
  > /usr/share/nginx/html/runtime-config.js
