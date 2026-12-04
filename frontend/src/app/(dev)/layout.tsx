import { ThemeArea } from "@/providers/theme-area"

// 개발용 화면 (/dev/...). 관리 영역 모양 그대로 둔다 (moa: specs/020-ui-foundation contracts/areas-and-routes.md)
//   사용자 화면 견본(/dev/ui)은 사용자 영역이라 (sample) 묶음에 따로 둔다. 화면 모드 공급자는 겹쳐 둘 수 없다
export default function DevLayout({ children }: { children: React.ReactNode }) {
  return <ThemeArea area="admin">{children}</ThemeArea>
}
