#!/usr/bin/env bash
# EC2(i15a504.p.ssafy.io)에서 실행 — 공인/사설 IP와 TURN 자격증명을 채워 넣고 coturn을 띄운다.
# 사용법: 이 디렉터리(infra/coturn)를 EC2로 복사한 뒤
#   TURN_USERNAME=bangbangbwa TURN_CREDENTIAL=<비밀번호> bash setup.sh
#
# TURN_CREDENTIAL은 frontend/.env의 VITE_TURN_CREDENTIAL과 반드시 같은 값이어야 한다.
# 새로 만들려면: openssl rand -hex 16
set -euo pipefail
cd "$(dirname "$0")"

: "${TURN_USERNAME:?TURN_USERNAME 환경 변수가 필요합니다}"
: "${TURN_CREDENTIAL:?TURN_CREDENTIAL 환경 변수가 필요합니다}"

PUBLIC_IP=$(curl -fsS http://checkip.amazonaws.com)
PRIVATE_IP=$(hostname -I | awk '{print $1}')
echo "external-ip=${PUBLIC_IP}/${PRIVATE_IP} 로 설정합니다"

sed -i "s|^external-ip=.*|external-ip=${PUBLIC_IP}/${PRIVATE_IP}|" turnserver.conf
sed -i "s|^user=.*|user=${TURN_USERNAME}:${TURN_CREDENTIAL}|" turnserver.conf

docker compose up -d
sleep 2
docker compose logs --tail 20 coturn
echo
echo "완료. EC2 보안 그룹에 3478/udp, 3478/tcp, 49160-49200/udp 인바운드가 열려 있는지 확인하세요."
