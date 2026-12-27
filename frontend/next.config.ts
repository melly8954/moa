import type { NextConfig } from "next"
import createNextIntlPlugin from "next-intl/plugin"

// 백엔드 프록시는 src/proxy.ts에 있다 (주소를 실행할 때 읽는다)
// 문구(next-intl)는 src/i18n/request.ts가 요청마다 고른다
// moa 015: 숏폼 영상(200MB)을 프록시로 넘기려고 요청 몸통 상한을 올린다. 기본 10MB를 넘으면 잘린 몸통이 간다 (specs/015-game-shortform research R5)
const nextConfig: NextConfig = {
  experimental: {
    proxyClientMaxBodySize: "210mb",
  },
}

export default createNextIntlPlugin("./src/i18n/request.ts")(nextConfig)
