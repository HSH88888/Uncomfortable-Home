# 글꼴 라이선스 (app/assets/fonts)

다섯 글꼴 모두 **SIL Open Font License 1.1** 이다. 앱에 넣기 위해
KS X 1001 2,350음절 + 앱이 쓰는 글자만 남기고 서브셋했다(원본 글꼴 이름은 그대로).

| 앱 안 파일 | 글꼴 | 만든 곳 | 라이선스 | 원본 |
|---|---|---|---|---|
| `Pretendard.otf` | Pretendard (고딕) | Kil Hyung-jin / Orioncactus | SIL OFL 1.1 ([`OFL-Pretendard.txt`](OFL-Pretendard.txt), [`OFL.txt`](OFL.txt)) | https://github.com/orioncactus/pretendard |
| `NanumMyeongjo.ttf` | 나눔명조 (명조) | NHN / Naver | SIL OFL 1.1 ([`OFL.txt`](OFL.txt)) | https://hangeul.naver.com |
| `D2Coding.ttf` | D2Coding (타자, 고정폭) | NAVER | SIL OFL 1.1 ([`OFL-D2Coding.txt`](OFL-D2Coding.txt)) | https://github.com/naver/d2-coding-font |
| `Gaegu.ttf` | Gaegu (손글씨) | The Gaegu Project Authors | SIL OFL 1.1 ([`OFL-Gaegu.txt`](OFL-Gaegu.txt)) | https://fonts.google.com/specimen/Gaegu |
| `Jua.ttf` | Jua (둥근) | The Jua Project Authors | SIL OFL 1.1 ([`OFL-Jua.txt`](OFL-Jua.txt)) | https://fonts.google.com/specimen/Jua |

서브셋은 `pyftsubset --text-file=chars.txt --layout-features='' --no-hinting`,
글자 목록은 KS X 1001 2,350음절 + ASCII + 앱이 쓰는 문장부호·기호다.
