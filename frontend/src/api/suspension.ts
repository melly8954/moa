import type { MySuspension } from "@/types/suspension"
import { http } from "./client"

// moa 021: 내 정지 (정지 띠, specs/021-member-suspension research R11). api.v1.suspension으로 부른다
//   정지 중이 아니면 서버가 204를 주고 여기서는 null이다
export const suspensionApi = {
  mine: () =>
    http
      .get<MySuspension | "">("/api/v1/users/me/suspension")
      .then((res) => (res.status === 204 ? null : res.data || null)),
}
