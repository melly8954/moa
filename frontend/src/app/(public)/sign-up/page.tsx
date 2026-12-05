"use client"

import { useQuery } from "@tanstack/react-query"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { useTranslations } from "next-intl"
import { api } from "@/api"
import { EmailCodeStep } from "@/components/auth/email-code-step"
import { useRedirectIfSignedIn } from "@/components/auth/use-redirect-if-signed-in"
import { LegalFooter } from "@/components/legal/legal-footer"
import { Alert, AlertDescription } from "@/components/ui/alert"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { signUpEmail } from "@/lib/sign-up-email"

// moa: 이메일 가입 1단계 (specs/019-basic-signup contracts/screens.md, US1-AC2·AC3·AC12, US2, FR-018)
// 코드를 맞히면 서버가 email_signup 쿠키(30분)를 심고, 인증한 이메일을 들고 /sign-up/account로 간다
// 메일이 꺼진 환경이면 안내만 보인다. 로그인한 사람이 열면 첫 화면으로 (FR-011)
// 메뉴로 여는 화면이 아니라 프로그램으로 등록하지 않는다
export default function SignUpPage() {
  const router = useRouter()
  const t = useTranslations("emailAuth")
  const tLinks = useTranslations("emailAuth.signInLinks")
  const tSignUp = useTranslations("signUp")
  const signedIn = useRedirectIfSignedIn()
  const availability = useQuery({
    queryKey: ["emailSignup", "availability"],
    queryFn: api.v1.emailSignup.availability,
  })

  if (signedIn) return null

  // 이미 쓰는 이메일(B506·B507)이면 찾기·로그인 길을 함께 보인다
  const errorExtra = (code: string) =>
    code === "B506" || code === "B507" ? (
      <span className="mt-1 flex flex-wrap gap-x-3">
        {code === "B506" && (
          <Link href="/sign-in/find" className="underline">
            {tLinks("find")}
          </Link>
        )}
        <Link href="/sign-in" className="underline">
          {tSignUp("backToSignIn")}
        </Link>
      </span>
    ) : null

  return (
    <>
      <Card className="w-full max-w-sm">
        <CardHeader>
          <CardTitle>
            <h1>{t("signUp.title")}</h1>
          </CardTitle>
          <CardDescription>{t("signUp.emailStepDescription")}</CardDescription>
        </CardHeader>
        <CardContent>
          {availability.data?.emailSignupEnabled === false ? (
            <Alert>
              <AlertDescription>{t("unavailable")}</AlertDescription>
            </Alert>
          ) : (
            <EmailCodeStep
              requestCode={(email) => api.v1.emailSignup.requestCode({ email })}
              verifyCode={(email, code) => api.v1.emailSignup.verifyCode({ email, code })}
              onVerified={(verified) => {
                signUpEmail.save(verified.email)
                // moa 2026-12-04: 소셜 회원의 이메일이면 새 가입 대신 그 계정에 아이디·비밀번호를 더한다 (FR-025, US5-AC7)
                if (verified.next === "ADD_CREDENTIALS" && verified.nickname) {
                  signUpEmail.saveTarget({
                    nickname: verified.nickname,
                    nicknameTag: verified.nicknameTag,
                    providers: verified.providers,
                  })
                  router.push("/sign-up/add-credentials")
                  return
                }
                router.push("/sign-up/account")
              }}
              sentMessage={(email) => t("signUp.codeSent", { email })}
              errorExtra={errorExtra}
            />
          )}
          <p className="mt-4 text-center text-sm">
            <Link href="/sign-in" className="underline underline-offset-4">
              {tSignUp("backToSignIn")}
            </Link>
          </p>
        </CardContent>
      </Card>
      <LegalFooter className="mt-4" />
    </>
  )
}
