# 글꼴

이력 내보내기 PDF(specs/026-history-export research R5)가 쓰는 한글 글꼴이다. 쓴 글자만 PDF에 부분 집합으로 들어간다.

| 파일 | 내용 |
|---|---|
| `NotoSansKR-Regular.ttf` | Noto Sans KR, 굵기 400 정적 판 (TrueType 윤곽, 약 6.2MB) |
| `OFL.txt` | SIL Open Font License 1.1 전문. 글꼴과 함께 배포해야 한다 |

## 출처

- 원본: Google Fonts 저장소의 가변 글꼴 `NotoSansKR[wght].ttf` (Version 2.004, 축 `wght` 100~900, 기본 100)
  - https://github.com/google/fonts/blob/main/ofl/notosanskr/NotoSansKR%5Bwght%5D.ttf
  - 받은 때: 2026-12-27, google/fonts `main` 커밋 `d50d12f162ef`
- 라이선스: 같은 폴더의 `OFL.txt` (https://github.com/google/fonts/blob/main/ofl/notosanskr/OFL.txt)
  - 예약 이름은 "Source"뿐이다. 이 판의 이름은 "Noto Sans KR"이라 걸리지 않는다

## 만든 방법

정적 TTF는 저장소에 없어서(가변 글꼴만 있다) 굵기 400으로 고정한 판을 만들었다. OpenPDF는 가변 축을 다루지 못하고, 원본의 기본 굵기는 Thin(100)이다.

```bash
pip install --target <임시 폴더> fonttools==4.69.1
python -m fontTools.varLib.instancer "NotoSansKR[wght].ttf" wght=400 --static --update-name-table -o NotoSansKR-Regular.ttf
```

결과: `fvar`·`gvar` 표가 없고, `OS/2.usWeightClass` 400, 이름 "Noto Sans KR Regular"(PostScript `NotoSansKR-Regular`). fontTools는 저장소에 두지 않는다.

다시 만들 때는 위 원본과 명령을 그대로 쓰고, 판이 바뀌면 이 문서의 판·커밋을 고친다.
