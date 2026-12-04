#!/bin/bash
M="docker exec msdsmysql mysql -uroot -proot_password -N"
echo "--- 表总数 ---"
$M -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='msds_dev';" 2>/dev/null
echo "--- 关键表行数 ---"
for t in sys_user sys_role sys_menu sys_dept sys_config; do
  c=$($M -e "SELECT COUNT(*) FROM msds_dev.$t;" 2>/dev/null)
  echo "$t = $c"
done
echo "--- 主要业务表(前10) ---"
$M -e "SELECT table_name, table_rows FROM information_schema.tables WHERE table_schema='msds_dev' ORDER BY table_rows DESC LIMIT 10;" 2>/dev/null
