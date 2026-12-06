import { redirect } from "next/navigation"
import { SETTINGS_PATH } from "@/lib/next-path"

// moa: 예전 마이페이지 계정 관리 탭 주소 (specs/018-member-withdrawal FR-001). 020에서 계정 관리가 설정 화면으로 옮겼다
//   (specs/020-ui-foundation FR-026, 2026-12-06 사용자 결정). 북마크·예전 링크를 위해 쿼리를 그대로 붙여 설정으로 보낸다
export default async function AccountManageRedirect(props: PageProps<"/account/profile/manage">) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(await props.searchParams)) {
    for (const v of [value].flat()) if (v !== undefined) params.append(key, v)
  }
  const query = params.toString()
  redirect(query ? `${SETTINGS_PATH}?${query}` : SETTINGS_PATH)
}
