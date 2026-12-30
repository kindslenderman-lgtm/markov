# MARKOV Raid 0.2.0 (아직 빌드/테스트 전)

## 빌드
- GitHub 저장소에 이 폴더 내용을 올리면(.github 포함) Actions 탭에서 jar를 받을 수 있음
- 또는 PC에 JDK 17 + Gradle 8.8 설치 후 `gradle build` → build/libs

## 사용 (치트 허용 월드)
장비 세트: 인벤토리를 원하는 구성으로 만든 뒤
- /markov set pmc save basic        (다시 실행하면 내용만 덮어씀)
- /markov set pmc give basic        (편집용으로 불러오기)
- /markov set pmc weight basic 50   (확률 가중치)
- /markov set pmc unlock basic 3    (PMC 3회 출격 후 해금)
- /markov set pmc cooldown basic 24 (인게임 시간, 기본 24)
- /markov set pmc enabled basic 0   (끄기, 1이면 켜기)
- /markov set pmc list / remove basic
- scav도 동일. 세트 이름은 영문/숫자

진행
- /markov raid pmc|scav <맵>   /markov raid end
- /markov status
- /markov pmc lock | unlock
- /markov reset   (100일 시작점을 지금으로)

맵 설정 (해당 위치에 서서 입력)
- /markov lobby set
- /markov map add factory / limit factory 36 / remove factory / list
- /markov spawn add factory pmc|scav|backup
- /markov spawn remove factory pmc 1
- /markov extract add factory gate both|pmc|scav 3 10   (반경 3블록, 인게임 10분 대기)
- /markov extract toggle|remove factory gate

기존 커맨드 연동 (우호도 등)
- /markov hook scav_start <커맨드>
- /markov hook scav_end <커맨드>   (pmc_start, pmc_end도 가능, 커맨드 없이 입력하면 삭제)

## 출격 화면
M 키 (설정에서 변경 가능) 또는 /markov menu (NPC 대화에서 실행 가능)
기본 맵: factory, pripyat, frontline, lab, oiltanker (스폰과 탈출구는 직접 등록)
- /markov map name lab 연구소
- /markov map info lab 의료품 많음|키카드 필요   (| 로 줄바꿈)
- /markov map pos lab 500 220   (화면 0~1000)
- /markov map lock lab / unlock lab   (퀘스트 해금용)
배경 교체: assets/markovraid/textures/gui/worldmap.png (1024x576)

## 시간
월드 인게임 시간(dayTime)을 그대로 사용. 하루 추가는 /time add 24000.
/time set 은 시간을 되돌릴 수 있고, doDaylightCycle 이 false면 시간이 멈춤.
사망 시 하루 추가는 기존 커맨드 시스템이 담당 (모드는 추가하지 않음).

## 아직 없는 것
상자 리젠과 우호도는 기존 시스템 사용.

## 확인할 한계
- 지급품 회수 범위는 인벤토리, 제작칸, 커서. 상자/가방/Curios 슬롯/바닥에 옮긴 지급품은 회수 안 됨
- 지급 탄약이 다른 총에 장전되면 표시가 사라짐
- 시간 초과는 사망과 동일 (플레이어를 사망 처리)
