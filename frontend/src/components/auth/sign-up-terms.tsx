"use client"

import { useQuery } from "@tanstack/react-query"
import Link from "next/link"
import { useTranslations } from "next-intl"
import { type Control, Controller, type FieldValues, type Path } from "react-hook-form"
import { api } from "@/api"
import { LegalDocument } from "@/components/legal/legal-document"
import { Checkbox } from "@/components/ui/checkbox"
import { Field, FieldContent, FieldLabel, FieldSet } from "@/components/ui/field"
import { termsText } from "@/content/terms"
import type { TermsType } from "@/types/oauth"

// moa: 가입 약관 동의 칸 (specs/012-terms-privacy FR-005, specs/019-basic-signup contracts/screens.md)
// 010 소셜 가입 화면(sign-up/nickname)과 같은 모양이다: 전문을 높이가 정해진 상자에 바로 보이고, 아래 링크로 문서 화면을 새 탭에서 연다
//   이용약관 전문은 공개 문서 API(가입 동의 버전), 개인정보 수집·이용 동의는 프론트 문안(content/terms)
// 폼에는 agreeService·agreePrivacy 두 boolean 칸이 있어야 한다
export const TERMS_FIELDS: { type: TermsType; field: "agreeService" | "agreePrivacy" }[] = [
  { type: "SERVICE", field: "agreeService" },
  { type: "PRIVACY", field: "agreePrivacy" },
]

export function useSignUpTerms() {
  const terms = useQuery({ queryKey: ["terms", "current"], queryFn: api.v1.terms.current })
  const versionOf = (type: TermsType) => terms.data?.terms.find((item) => item.type === type)?.version
  const serviceVersion = versionOf("SERVICE")
  const service = useQuery({
    queryKey: ["legal", "terms", "versions", serviceVersion],
    queryFn: () => api.v1.legal.version("terms", serviceVersion ?? ""),
    enabled: serviceVersion !== undefined,
  })
  const privacyVersion = versionOf("PRIVACY")
  const privacyText = privacyVersion === undefined ? undefined : termsText("PRIVACY", privacyVersion)
  return {
    versionOf,
    service: service.data,
    privacyText,
    ready: service.data !== undefined && privacyText !== undefined,
    failed: terms.isError || service.isError,
    refetch: () => terms.refetch(),
  }
}

type Terms = ReturnType<typeof useSignUpTerms>

export function SignUpTermsFields<T extends FieldValues>({ control, terms }: { control: Control<T>; terms: Terms }) {
  const t = useTranslations("signUp")
  const tLegal = useTranslations("legal")
  return (
    <FieldSet>
      {TERMS_FIELDS.map(({ type, field: name }) => {
        const ready = type === "SERVICE" ? terms.service !== undefined : terms.privacyText !== undefined
        return (
          <Controller
            key={type}
            name={name as Path<T>}
            control={control}
            render={({ field, fieldState }) => (
              <Field orientation="horizontal" data-invalid={fieldState.invalid}>
                <Checkbox
                  id={name}
                  checked={field.value === true}
                  onCheckedChange={(checked) => field.onChange(checked === true)}
                  disabled={!ready}
                  aria-invalid={fieldState.invalid}
                />
                <FieldContent className="min-w-0">
                  <FieldLabel htmlFor={name}>{t(`terms.${type}`)}</FieldLabel>
                  {type === "SERVICE" && terms.service && (
                    <>
                      <LegalDocument content={terms.service} compact label={t(`terms.${type}`)} />
                      <LegalLink href="/terms">{tLegal("more")}</LegalLink>
                    </>
                  )}
                  {type === "PRIVACY" && terms.privacyText && (
                    <>
                      <p
                        role="region"
                        aria-label={t(`terms.${type}`)}
                        tabIndex={0}
                        className="max-h-48 overflow-y-auto rounded-md border bg-muted/30 p-3 text-sm whitespace-pre-line"
                      >
                        {terms.privacyText.body}
                      </p>
                      <LegalLink href="/privacy">{tLegal("viewPrivacy")}</LegalLink>
                    </>
                  )}
                </FieldContent>
              </Field>
            )}
          />
        )
      })}
    </FieldSet>
  )
}

// 약관 칸 아래 링크. 쓰던 내용을 잃지 않게 새 탭에서 연다 (specs/012-terms-privacy FR-005)
function LegalLink({ href, children }: { href: string; children: React.ReactNode }) {
  return (
    <Link href={href} target="_blank" rel="noopener" className="w-fit text-sm font-medium underline underline-offset-4">
      {children}
    </Link>
  )
}
