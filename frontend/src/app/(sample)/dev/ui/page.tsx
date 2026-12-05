import { notFound } from "next/navigation"
import { UiSample } from "./ui-sample"

// 사용자 화면 견본: 셸, 단추, 배지, 상태(자리 표시·빈 결과·오류) (moa: specs/020-ui-foundation T032·T041, quickstart.md)
// 개발 서버에서만 열린다. 운영 빌드에서 열려면(화면 테스트) 실행할 때 SHOW_DEV_PAGES=true를 준다
export const dynamic = "force-dynamic"

export default function UiSamplePage() {
  if (process.env.NODE_ENV === "production" && process.env.SHOW_DEV_PAGES !== "true") notFound()
  return <UiSample />
}
