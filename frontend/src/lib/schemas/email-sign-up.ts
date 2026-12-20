import { z } from "zod"
import { NICKNAME_PATTERN } from "./sign-up"

// moa: 이메일 가입 (specs/019-basic-signup FR-003·FR-004, contracts/screens.md)
// 규칙(잠정)은 백엔드 LoginIdPolicy·PasswordPolicy와 같다. 예약 아이디는 서버가 막는다(V001 칸 오류)
// 오류 문구는 messages/ko.json의 키로 적는다. 화면이 fieldErrorText()로 바꿔 보인다

export const emailSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, "emailAuth.emailRequired")
    .max(254, "emailAuth.emailInvalid")
    .email("emailAuth.emailInvalid"),
})

export type EmailInput = z.infer<typeof emailSchema>

export const CODE_PATTERN = /^\d{6}$/

// 아이디는 서버가 앞뒤 공백을 지우고 소문자로 바꾼다. 화면도 같은 값으로 검사한다
export const LOGIN_ID_PATTERN = /^[a-z][a-z0-9_]{3,19}$/
export const normalizeLoginId = (value: string) => value.trim().toLowerCase()

const hasLetter = (v: string) => /[A-Za-z]/.test(v)
const hasDigit = (v: string) => /\d/.test(v)

const loginIdField = z
  .string()
  .refine((v) => normalizeLoginId(v).length > 0, "emailAuth.signUp.loginIdRequired")
  .refine(
    (v) => normalizeLoginId(v).length === 0 || LOGIN_ID_PATTERN.test(normalizeLoginId(v)),
    "emailAuth.signUp.loginIdRule",
  )

// 비밀번호는 자르지 않는다 (공백도 글자다)
const passwordField = z
  .string()
  .refine((v) => v.length > 0, "emailAuth.signUp.passwordRequired")
  .refine(
    (v) => v.length === 0 || (v.length >= 8 && v.length <= 100 && hasLetter(v) && hasDigit(v)),
    "emailAuth.signUp.passwordRule",
  )

export const emailSignUpSchema = z
  .object({
    loginId: loginIdField,
    password: passwordField,
    passwordConfirm: z.string(),
    nickname: z
      .string()
      .normalize("NFC")
      .trim()
      .min(1, "signUp.nicknameRequired")
      .regex(NICKNAME_PATTERN, "signUp.nicknameRule"),
    agreeService: z.boolean().refine((v) => v, "signUp.termsRequired"),
    agreePrivacy: z.boolean().refine((v) => v, "signUp.termsRequired"),
  })
  .refine((v) => v.password.length === 0 || v.password.toLowerCase() !== normalizeLoginId(v.loginId), {
    message: "emailAuth.signUp.passwordSameAsLoginId",
    path: ["password"],
  })
  .refine((v) => v.password === v.passwordConfirm, {
    message: "emailAuth.signUp.passwordMismatch",
    path: ["passwordConfirm"],
  })

export type EmailSignUpInput = z.infer<typeof emailSignUpSchema>

// moa: 소셜 계정에 아이디·비밀번호 더하기 (specs/019-basic-signup FR-025, US5-AC7~AC12). 규칙은 가입과 같고 약관은 없다
// moa 2026-12-12: 닉네임은 "지금 닉네임 그대로"(기본)나 "새로 정하기". 새로 정할 때만 닉네임 규칙(009·010과 같다)을 본다
export const NICKNAME_MODES = ["KEEP", "NEW"] as const

export const emailCredentialsSchema = z
  .object({
    loginId: loginIdField,
    password: passwordField,
    passwordConfirm: z.string(),
    nicknameMode: z.enum(NICKNAME_MODES),
    nickname: z.string(),
  })
  .refine((v) => v.nicknameMode === "KEEP" || v.nickname.normalize("NFC").trim().length > 0, {
    message: "signUp.nicknameRequired",
    path: ["nickname"],
  })
  .refine(
    (v) => {
      const nickname = v.nickname.normalize("NFC").trim()
      return v.nicknameMode === "KEEP" || nickname.length === 0 || NICKNAME_PATTERN.test(nickname)
    },
    { message: "signUp.nicknameRule", path: ["nickname"] },
  )
  .refine((v) => v.password.length === 0 || v.password.toLowerCase() !== normalizeLoginId(v.loginId), {
    message: "emailAuth.signUp.passwordSameAsLoginId",
    path: ["password"],
  })
  .refine((v) => v.password === v.passwordConfirm, {
    message: "emailAuth.signUp.passwordMismatch",
    path: ["passwordConfirm"],
  })

export type EmailCredentialsInput = z.infer<typeof emailCredentialsSchema>

// moa: 비밀번호 재설정 2단계 (specs/019-basic-signup US3-AC3·AC4). 규칙은 가입 비밀번호와 같다(FR-004)
// 아이디는 코드를 맞힌 뒤 서버가 알려 준 값이다. 같은 비밀번호를 막는다
export const passwordResetSchema = (loginId: string) =>
  z
    .object({
      newPassword: z
        .string()
        .refine((v) => v.length > 0, "emailAuth.signUp.passwordRequired")
        .refine(
          (v) => v.length === 0 || (v.length >= 8 && v.length <= 100 && hasLetter(v) && hasDigit(v)),
          "emailAuth.signUp.passwordRule",
        ),
      newPasswordConfirm: z.string(),
    })
    .refine((v) => v.newPassword.length === 0 || v.newPassword.toLowerCase() !== loginId.toLowerCase(), {
      message: "emailAuth.signUp.passwordSameAsLoginId",
      path: ["newPassword"],
    })
    .refine((v) => v.newPassword === v.newPasswordConfirm, {
      message: "emailAuth.signUp.passwordMismatch",
      path: ["newPasswordConfirm"],
    })

export type PasswordResetInput = z.infer<ReturnType<typeof passwordResetSchema>>
