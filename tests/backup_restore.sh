#!/bin/sh
# Disposable CI-only restore target, never application/development data.
set -eu
: "${MYSQL_SERVICE_ID:?CI service required}"
test "${RESTORE_DATABASE:-}" = water_leak_restore_test
# The named Docker service is provisioned only by this repository's CI workflow.
# Passwords below are explicit disposable test credentials, never deployment defaults.
docker exec -i "$MYSQL_SERVICE_ID" sh -c 'umask 077; cat > /tmp/restore-client.cnf' <<'CONFIG'
[client]
user=root
password=ci-isolated-root-only
CONFIG
docker exec "$MYSQL_SERVICE_ID" mysqldump --defaults-extra-file=/tmp/restore-client.cnf --single-transaction --routines --triggers --no-tablespaces water_leak_foundation_test > target/restore-test.sql
docker exec "$MYSQL_SERVICE_ID" mysql --defaults-extra-file=/tmp/restore-client.cnf -e 'CREATE DATABASE water_leak_restore_test;'
docker exec -i "$MYSQL_SERVICE_ID" mysql --defaults-extra-file=/tmp/restore-client.cnf water_leak_restore_test < target/restore-test.sql
for table in users devices sensors calibrations detection_configs telemetry_samples measurement_results alerts notification_jobs test_runs audit_logs flyway_schema_history; do
  original=$(docker exec "$MYSQL_SERVICE_ID" mysql --defaults-extra-file=/tmp/restore-client.cnf -Nse "SELECT COUNT(*) FROM water_leak_foundation_test.$table")
  restored=$(docker exec "$MYSQL_SERVICE_ID" mysql --defaults-extra-file=/tmp/restore-client.cnf -Nse "SELECT COUNT(*) FROM water_leak_restore_test.$table")
  test "$original" = "$restored"
  echo "$table: $original rows restored"
done
docker exec "$MYSQL_SERVICE_ID" mysql --defaults-extra-file=/tmp/restore-client.cnf -Nse 'SELECT COUNT(*) FROM water_leak_restore_test.measurement_results m LEFT JOIN water_leak_restore_test.telemetry_samples s ON s.id=m.sample_id WHERE s.id IS NULL' | { read count; test "$count" = 0; }
sha256sum target/restore-test.sql > target/restore-test.sha256
docker exec "$MYSQL_SERVICE_ID" sh -c 'rm -f /tmp/restore-client.cnf'
rm target/restore-test.sql
echo 'Isolated backup/restore counts and measurement references PASS'
