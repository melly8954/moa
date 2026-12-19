// moa: 생성 타입의 선택 칸(@Nullable → `field?: T`)이 null도 받게 한다. 안쪽 객체·배열까지 같다
//   서버는 빈 값을 빼지 않고 null로 보낸다. 화면이 `=== null`로 구별하거나 테스트 자료가 null이면 이것으로 감싼다
export type WithNull<T> = T extends readonly (infer U)[]
  ? WithNull<U>[]
  : T extends object
    ? { [K in keyof T]: undefined extends T[K] ? WithNull<T[K]> | null : WithNull<T[K]> }
    : T
