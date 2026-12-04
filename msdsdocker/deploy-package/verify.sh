#!/bin/bash
echo "=== 1. Nginx 健康 ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" http://127.0.0.1/health
echo "=== 2. 前端首页 ==="
curl -s -o /dev/null -w "HTTP %{http_code}, size=%{size_download}\n" http://127.0.0.1/
echo "=== 3. 验证码接口(后端直连) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" http://127.0.0.1:18080/captchaImage
echo "=== 4. 验证码接口(经nginx代理) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" http://127.0.0.1/prod-api/captchaImage
echo "=== 5. 后端返回内容抽样 ==="
curl -s http://127.0.0.1/prod-api/captchaImage | head -c 120; echo
echo "=== 6. 首页HTML抽样 ==="
curl -s http://127.0.0.1/ | head -c 300; echo
