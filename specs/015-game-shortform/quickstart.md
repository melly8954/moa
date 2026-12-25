# Quickstart: 게임 플레이 숏폼

1. 데모를 띄운다: `docker compose -f demo/compose.yaml up -d --build` (백엔드 이미지에 ffmpeg가 들어 있다)
2. http://localhost:3100 에 `user`로 로그인한다. 홈이 세로 피드다. 처음엔 숏폼이 없어 "올리기"가 보인다
3. "올리기"로 3~60초 영상(MP4·MOV·WebM)을 고르고 게임을 정해 올린다. 내 숏폼에 "처리 중"으로 보이고, 끝나면 알림이 온다
4. 홈에서 위아래로 넘기며 가운데 숏폼만 재생되는지, 소리 단추·좋아요가 되는지 본다
5. 탐색(`/explore`)에서 게임·포지션을 걸러 보고 썸네일을 눌러 뷰어를 연다. 주소를 다른 창에 붙여도 그 숏폼부터 열린다
6. 내 숏폼(`/my-shorts`)에서 설명을 고치고 지운다

검사: 백엔드 `./gradlew build`, 프론트 `npm run check`. 인수 테스트와 e2e는 PR CI가 돈다.
