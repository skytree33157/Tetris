# 테스트 결과

[README](../README.md) · [요구사항·코드·테스트·PR 연결](requirements-and-evidence.md)

[생성 확률](#블록-생성-확률-검증) · [커버리지](#커버리지-기록) · [속도](#하강-속도와-레벨) · [아이템·NEXT](#아이템과-next) · [점수](#점수-계산) · [색상·표시](#색상-모드와-아이템-표시) · [설정·기록](#설정과-스코어보드) · [3차 기능](#3차-기능-검증) · [전체 테스트 메서드](#전체-테스트-메서드) · [CHALLENGE](#challenge-실행-결과)


2026-12-01 로컬 실행 기준입니다. 필수 기능은 [PR #106의 테스트 보완 커밋 26f73ac](https://github.com/skytree33157/Tetris/commit/26f73acc5a5443c716a39b0e7bcd4022c8a7a3ef) 기준으로 Windows에서 JDK 21.0.6, Gradle 9.2.0, JaCoCo 0.8.11로 실행했습니다.

| 항목 | 실제 결과 | 판정 |
|---|---|---|
| 테스트 클래스 | 63개 | 전체 실행 |
| 테스트 케이스 | 421개 성공 / 실패 0 / 오류 0 / 건너뜀 0 | 통과 |
| 블록 생성 분포 | 7개 분포 검사, 각 100,000회. 최대 상대오차 1.864% | 상대오차 5% 기준 통과 |
| 라인 커버리지 | 3,920 / 5,535줄, **70.82%** | 기말 70% 기준 통과 |

JUnit 테스트 메서드는 351개이며, 파라미터별 실행과 반복 실행을 포함한 테스트 케이스는 421개입니다.

## 블록 생성 확률 검증

모든 분포 검사가 통과했습니다. [BlockFactory](../src/main/java/blocks/core/BlockFactory.java)를 검사별 100,000회 호출했습니다.
- 테스트 코드: [BlockFactoryTest](../src/test/java/blocks/core/BlockFactoryTest.java)
- 고정 seed는 `20261007`입니다. 기본·공개 API의 표본과 오차는 실행할 때마다 달라집니다.
- 관련 PR: [#35](https://github.com/skytree33157/Tetris/pull/35), [#44](https://github.com/skytree33157/Tetris/pull/44)

| 난이도 | I 기대 확률 | 고정 seed 검사 최대 상대오차 | 공개 API 검사 최대 상대오차 | 판정 |
|---|---:|---:|---:|---|
| EASY | 12/72 ≈ 16.67% | 1.864% | 1.204% | 통과 |
| NORMAL | 1/7 ≈ 14.29% | 1.160% | 1.720% | 통과 |
| HARD | 8/68 ≈ 11.76% | 1.135% | 1.075% | 통과 |

인자 없는 기본 생성 API는 NORMAL 분포를 검사하며, 최대 상대오차 **1.437%**로 통과했습니다. 다른 6종의 기대 확률은 EASY 각 10/72, NORMAL 각 1/7, HARD 각 10/68입니다.

<details>
<summary>실제 생성 개수 — 각 행 100,000회, I/O/T/S/Z/J/L 순서</summary>

| 검사 | I | O | T | S | Z | J | L |
|---|---:|---:|---:|---:|---:|---:|---:|
| default NORMAL | 14,181 | 14,491 | 14,152 | 14,320 | 14,304 | 14,257 | 14,295 |
| seeded EASY | 16,810 | 13,815 | 13,848 | 14,007 | 14,076 | 13,814 | 13,630 |
| seeded NORMAL | 14,384 | 14,240 | 14,276 | 14,398 | 14,352 | 14,230 | 14,120 |
| seeded HARD | 11,872 | 14,656 | 14,691 | 14,791 | 14,818 | 14,633 | 14,539 |
| public EASY | 16,466 | 13,991 | 14,039 | 13,924 | 13,722 | 13,914 | 13,944 |
| public NORMAL | 14,040 | 14,297 | 14,284 | 14,378 | 14,509 | 14,188 | 14,304 |
| public HARD | 11,736 | 14,725 | 14,813 | 14,558 | 14,683 | 14,621 | 14,864 |

원본: `TEST-blocks.core.BlockFactoryTest.xml`의 `system-out`.

</details>

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 고정 seed로 난이도별 생성 확률 검사 (EASY·NORMAL·HARD, 3회) | [BlockFactoryTest.generatedBlocksFollowDifficultyProbabilities()](../src/test/java/blocks/core/BlockFactoryTest.java#L28) |
| 공개 생성 API의 난이도별 분포 검사 (EASY·NORMAL·HARD, 3회) | [BlockFactoryTest.publicFactoryUsesRequestedDifficulty()](../src/test/java/blocks/core/BlockFactoryTest.java#L41) |
| 인자 없는 API의 NORMAL 분포 검사 | [BlockFactoryTest.noArgumentFactoryPreservesNormalDistribution()](../src/test/java/blocks/core/BlockFactoryTest.java#L51) |
| EASY에서 후보 거부 후 블록 종류 재추첨 | [BlockFactoryTest.easyReselectsCandidateAfterRejection()](../src/test/java/blocks/core/BlockFactoryTest.java#L62) |
| EASY 수락 확률의 경계값 처리 | [BlockFactoryTest.easyRejectsAtAcceptanceBoundary()](../src/test/java/blocks/core/BlockFactoryTest.java#L70) |
| HARD에서 경계값의 I형 거부 후 후보 재추첨 | [BlockFactoryTest.hardReselectsCandidateAfterRejectingIAtBoundary()](../src/test/java/blocks/core/BlockFactoryTest.java#L77) |
| 선택한 타입에 맞는 테트로미노 클래스 생성 | [BlockFactoryTest.selectedTypesProduceMatchingTetrominoClasses()](../src/test/java/blocks/core/BlockFactoryTest.java#L85) |
| 생성된 블록 간 상태 독립성 | [BlockFactoryTest.eachGenerationProducesIndependentBlockState()](../src/test/java/blocks/core/BlockFactoryTest.java#L97) |
| 난이도 인자 누락 거부 | [BlockFactoryTest.rejectsMissingDifficulty()](../src/test/java/blocks/core/BlockFactoryTest.java#L110) |
| 난수 생성기 누락 거부 | [BlockFactoryTest.rejectsMissingRandomGenerator()](../src/test/java/blocks/core/BlockFactoryTest.java#L115) |

## 커버리지 기록

| 구분 | 줄 수 |
|---|---:|
| 테스트에서 실행된 줄 | 3,920 |
| 실행되지 않은 줄 | 1,615 |
| 보고서 전체 | 5,535 |
| 라인 커버리지 | **70.82%** |

[build.gradle](../build.gradle)의 보고서와 최소 기준 검증은 같은 범위를 사용합니다. `Main.class`, `ui`, `menu/views`를 제외하며 `menu/screens`는 포함합니다. 라인 커버리지는 JaCoCo XML의 `LINE` 카운터를 사용했고, 같은 실행에서 `jacocoTestCoverageVerification`의 70% 조건도 통과했습니다.

## 하강 속도와 레벨

초기 1초, 블록·줄 기준 상승, 난이도별 속도표, Slow 지속·상한, 최대 레벨·최소 간격을 검사합니다.

[테스트 코드](../src/test/java/game/GameStateManagerTest.java) · [속도 설명](../README.md#레벨과-하강-속도) · [PR #49](https://github.com/skytree33157/Tetris/pull/49)

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 초기 레벨·하강 간격 | [GameStateManagerTest.startsWithDefaultState()](../src/test/java/game/GameStateManagerTest.java#L20) |
| 블록 25개 고정 시 레벨 상승 | [GameStateManagerTest.levelsUpAfterTwentyFiveBlocks()](../src/test/java/game/GameStateManagerTest.java#L32) |
| 8줄 삭제 시 레벨 상승·진행도 초기화·누적 줄 수 | [GameStateManagerTest.levelsUpAfterEightLinesAndResetsBothCounters()](../src/test/java/game/GameStateManagerTest.java#L46) |
| HUD용 레벨업 기준값 | [GameStateManagerTest.levelSettingsExposeThresholds()](../src/test/java/game/GameStateManagerTest.java#L60) |
| 난이도별 레벨 속도표 | [GameStateManagerTest.dropSpeedTableDependsOnDifficulty()](../src/test/java/game/GameStateManagerTest.java#L68) |
| 같은 레벨에서 난이도별 속도 순서 | [GameStateManagerTest.harderDifficultyIsFasterAtSameLevel()](../src/test/java/game/GameStateManagerTest.java#L80) |
| Slow 감속과 10블록 뒤 복구 | [GameStateManagerTest.slowItemLowersSpeedForTenBlocks()](../src/test/java/game/GameStateManagerTest.java#L95) |
| Slow의 초기 하강 간격 상한 | [GameStateManagerTest.slowItemNeverGoesBelowInitialSpeed()](../src/test/java/game/GameStateManagerTest.java#L114) |
| 최대 레벨·최소 하강 간격 제한 | [GameStateManagerTest.levelAndDropSpeedAreCapped()](../src/test/java/game/GameStateManagerTest.java#L125) |
| 게임 오버 상태 설정 | [GameStateManagerTest.canSetGameOver()](../src/test/java/game/GameStateManagerTest.java#L136) |

## 아이템과 NEXT

| 확인 범위 | 테스트 코드 | 실제 결과 |
|---|---|---|
| 아이템 생성·부착 위치 | [BlockFactoryItemTest](../src/test/java/blocks/core/BlockFactoryItemTest.java) | 5개 통과 |
| Registry 등록·표시 정보 | [ItemRegistryTest](../src/test/java/item/core/ItemRegistryTest.java) | 5개 통과 |
| Bomb·Bonus·Slow 타입 | [아이템 타입 테스트](../src/test/java/item/types) | 각각 1·2·2개 통과 |
| 고정·아이템 공급·효과·애니메이션 등 | [ActionControllerTest](../src/test/java/game/ActionControllerTest.java) | 19개 통과 |
| NEXT 패널 | [BlockPreviewPanelTest](../src/test/java/game/BlockPreviewPanelTest.java) | 4개 통과 |

ActionControllerTest에는 10줄 경계 뒤 새 NEXT 공급·일반 모드 제외, L 행 삭제·점수, W 접촉·하부 제거, Bomb 애니메이션, P/S 발동 검사가 포함됩니다. 

[아이템 규칙](items.md) · 관련 PR [#38](https://github.com/skytree33157/Tetris/pull/38), [#45](https://github.com/skytree33157/Tetris/pull/45), [#47](https://github.com/skytree33157/Tetris/pull/47), [#52](https://github.com/skytree33157/Tetris/pull/52)

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 아이템 종류 지정·기존 생성 API 호환 | [BlockFactoryItemTest.specifiedAndLegacyApisCreateRequestedItems()](../src/test/java/blocks/core/BlockFactoryItemTest.java#L14) |
| 무작위 생성 API가 등록된 아이템 반환 | [BlockFactoryItemTest.randomItemApisReturnRegisteredItems()](../src/test/java/blocks/core/BlockFactoryItemTest.java#L30) |
| 채워진 칸에 표시 마커 한 개 부착 | [BlockFactoryItemTest.attachedItemsHaveExactlyOneMarkerOnOccupiedCells()](../src/test/java/blocks/core/BlockFactoryItemTest.java#L41) |
| 표시 위치 선택 시 빈칸 제외·모든 채워진 칸 선택 가능 | [BlockFactoryItemTest.occupiedCellSelectionNeverPicksHolesAndReachesEveryCell()](../src/test/java/blocks/core/BlockFactoryItemTest.java#L66) |
| 필수 인자 누락·빈 모양 입력 거부 | [BlockFactoryItemTest.rejectsMissingArgumentsAndEmptyShape()](../src/test/java/blocks/core/BlockFactoryItemTest.java#L80) |
| 고유 문자·원본 블록 스타일 유지 | [ItemRegistryTest.builtInSymbolsAreDistinctAndSourceStyleIsPreserved()](../src/test/java/item/core/ItemRegistryTest.java#L31) |
| 고정 seed의 무작위 생성에서 아이템 5종 균등 분포 | [ItemRegistryTest.seededRandomCreationUsesAllFiveRegisteredKindsEqually()](../src/test/java/item/core/ItemRegistryTest.java#L52) |
| 새 아이템 등록 시 난이도 전달·추첨 후보 참여 | [ItemRegistryTest.newRegistrationPassesDifficultyAndImmediatelyJoinsRandomCandidates()](../src/test/java/item/core/ItemRegistryTest.java#L64) |
| 중복·잘못된 등록 거부 후 기존 추첨 후보 유지 | [ItemRegistryTest.rejectsDuplicateAndInvalidRegistrationsWithoutChangingCandidates()](../src/test/java/item/core/ItemRegistryTest.java#L77) |
| 등록된 Slow 아이템 생성·표시 정보 조회 | [ItemRegistryTest.slowIsAvailableAsRegisteredItem()](../src/test/java/item/core/ItemRegistryTest.java#L94) |
| Bomb의 1×1 모양·현재 위치에 따른 폭발 대상 | [BombItemTest.bombIsOneCellAndTargetFollowsPosition()](../src/test/java/item/types/BombItemTest.java#L9) |
| 표시 칸·원본 모양·타입의 네 번 회전 후 유지 | [BonusItemTest.markerPreservesSourceShapeAndTypeThroughFourRotations()](../src/test/java/item/types/BonusItemTest.java#L10) |
| 빈칸·모양 범위 밖 표시 위치 거부 | [BonusItemTest.rejectsEmptyAndOutOfBoundsMarkers()](../src/test/java/item/types/BonusItemTest.java#L35) |
| 표시 칸·원본 모양·타입의 네 번 회전 후 유지 | [SlowItemTest.markerPreservesSourceShapeAndTypeThroughFourRotations()](../src/test/java/item/types/SlowItemTest.java#L10) |
| 빈칸·모양 범위 밖 표시 위치 거부 | [SlowItemTest.rejectsEmptyAndOutOfBoundsMarkers()](../src/test/java/item/types/SlowItemTest.java#L35) |
| 고정 후 기존 NEXT가 현재 블록으로 전환 | [ActionControllerTest.nextBlockBecomesCurrentAfterLock()](../src/test/java/game/ActionControllerTest.java#L117) |
| 애니메이션 미설정 시 즉시 줄 삭제 | [ActionControllerTest.clearsImmediatelyWithoutAnimation()](../src/test/java/game/ActionControllerTest.java#L132) |
| 줄 삭제 애니메이션 중 대상 행 유지 | [ActionControllerTest.keepsRowsDuringAnimation()](../src/test/java/game/ActionControllerTest.java#L143) |
| 애니메이션 중 조작 입력 제한 | [ActionControllerTest.ignoresInputDuringAnimation()](../src/test/java/game/ActionControllerTest.java#L154) |
| 애니메이션 종료 후 줄 삭제 완료 | [ActionControllerTest.completesLineClearAfterAnimation()](../src/test/java/game/ActionControllerTest.java#L163) |
| Bomb의 제거 전 폭발 표시 | [ActionControllerTest.animatesBombClearedCellsBeforeRemovingThem()](../src/test/java/game/ActionControllerTest.java#L178) |
| 아이템 모드에서 10줄 삭제 후 아이템 공급 | [ActionControllerTest.itemModeSpawnsItemAfterTenLines()](../src/test/java/game/ActionControllerTest.java#L201) |
| 일반 모드에서 아이템 공급 제외 | [ActionControllerTest.normalModeNeverSpawnsItem()](../src/test/java/game/ActionControllerTest.java#L213) |
| 누적 삭제 줄 수가 정확히 10일 때 아이템 공급 | [ActionControllerTest.itemModeSpawnsAnItemWhenLineCountReachesTenExactly()](../src/test/java/game/ActionControllerTest.java#L225) |
| 보드 양쪽 벽·고정 블록에서 이동 제한 | [ActionControllerTest.movementStopsAtBothBoardEdgesAndAtFixedBlocks()](../src/test/java/game/ActionControllerTest.java#L244) |
| 아래쪽 충돌 시 장애물 위에 블록 고정 | [ActionControllerTest.downwardCollisionLocksTheBlockOnTopOfTheObstacle()](../src/test/java/game/ActionControllerTest.java#L277) |
| 하드드롭 고정 위치·실제 이동 거리 | [ActionControllerTest.hardDropLocksAtTheLowestValidPositionAndReturnsDistance()](../src/test/java/game/ActionControllerTest.java#L302) |
| 상단 여유 공간에 고정 시 게임 오버 | [ActionControllerTest.lockingIntoHiddenRowsCausesGameOver()](../src/test/java/game/ActionControllerTest.java#L322) |
| L 표시 행 삭제·줄 삭제 점수 | [ActionControllerTest.lineClearItemClearsItsMarkedRowAndAwardsLinePoints()](../src/test/java/game/ActionControllerTest.java#L339) |
| 행 삭제 시 Bonus·Slow 효과의 한 번 적용 | [ActionControllerTest.bonusAndSlowMarkersApplyTheirEffectsOnceWhenTheirLineClears()](../src/test/java/game/ActionControllerTest.java#L364) |
| Weight 접촉 후 아래 칸 제거·좌우 이동 제한 | [ActionControllerTest.weightItemClearsTheRowBelowWhenItLandsAndCannotSlideAfterLock()](../src/test/java/game/ActionControllerTest.java#L396) |
| NEXT 패널의 크기·검정 배경 초기화 | [BlockPreviewPanelTest.constructorUsesFixedPreviewSizeAndBlackBackground()](../src/test/java/game/BlockPreviewPanelTest.java#L54) |
| NEXT 블록이 없을 때 배경만 표시 | [BlockPreviewPanelTest.emptyPreviewPaintsOnlyTheBackground()](../src/test/java/game/BlockPreviewPanelTest.java#L62) |
| NEXT 블록 중앙 표시·비우기 | [BlockPreviewPanelTest.setBlockCentersAndRendersBlockThenClearsIt()](../src/test/java/game/BlockPreviewPanelTest.java#L70) |

## 점수 계산

**ScoreManagerTest 9개 통과.** 하강 거리·방식·레벨·난이도, 배율 정규화·반올림, 콤보·퍼펙트 클리어 배율, P 개수별 고정 보너스, 초기화·잘못된 입력을 검사합니다.

[테스트 코드](../src/test/java/score/ScoreManagerTest.java) · [점수 규칙](scoring.md) · [PR #37](https://github.com/skytree33157/Tetris/pull/37)

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 하강 거리·방식·레벨·난이도별 점수 | [ScoreManagerTest.dropPointsFollowDistanceTypeLevelAndDifficulty()](../src/test/java/score/ScoreManagerTest.java#L9) |
| 줄 삭제 기본 점수·레벨 배율 정규화 | [ScoreManagerTest.firstClearUsesBasePointsAndLevelNormalization()](../src/test/java/score/ScoreManagerTest.java#L24) |
| 난이도 배율 적용 순서·반올림 | [ScoreManagerTest.difficultyIsAppliedAfterNormalizationAndBeforeRounding()](../src/test/java/score/ScoreManagerTest.java#L37) |
| 콤보·퍼펙트 클리어·난이도 배율의 최댓값 | [ScoreManagerTest.comboPerfectClearAndDifficultyReachDocumentedMaximum()](../src/test/java/score/ScoreManagerTest.java#L44) |
| 줄 삭제 실패 시 콤보 초기화·다른 점수와의 독립성 | [ScoreManagerTest.emptyClearResetsComboButBonusAndDropsDoNot()](../src/test/java/score/ScoreManagerTest.java#L56) |
| P 개수별 고정 보너스·난이도 적용 | [ScoreManagerTest.bonusIsFixedPerItemAndUsesDifficultyOnly()](../src/test/java/score/ScoreManagerTest.java#L70) |
| 점수·콤보 초기화 후 난이도 유지 | [ScoreManagerTest.resetClearsScoreAndComboWithoutLosingDifficulty()](../src/test/java/score/ScoreManagerTest.java#L80) |
| 기본 생성자의 NORMAL 정책 호환 | [ScoreManagerTest.defaultConstructorKeepsNormalPolicyAcrossMixedEvents()](../src/test/java/score/ScoreManagerTest.java#L88) |
| 잘못된 개수·레벨 입력 시 점수·콤보 유지 | [ScoreManagerTest.invalidCountsAndLevelsDoNotChangeScoreOrCombo()](../src/test/java/score/ScoreManagerTest.java#L99) |

## 색상 모드와 아이템 표시

**BlockStyleTest 3개, BlockRendererTest 7개, ItemAppearanceResolverTest 4개 통과.** 색·패턴, 일반 칸과 아이템 칸, 저장 전후의 렌더링·문자 복원을 검사합니다. 

[스타일 테스트](../src/test/java/blocks/style/BlockStyleTest.java) · [렌더러 테스트](../src/test/java/ui/BlockRendererTest.java) · [저장·복원 테스트](../src/test/java/ui/ItemAppearanceResolverTest.java)

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 색상 모드별 7종 블록의 색·패턴 구분 | [BlockStyleTest.sevenBlocksHaveDistinctColorsAndPatternsInEveryMode()](../src/test/java/blocks/style/BlockStyleTest.java#L11) |
| 색상 모드별 특수 아이템 전용 스타일 유지 | [BlockStyleTest.specialItemsKeepDedicatedStylesAcrossModes()](../src/test/java/blocks/style/BlockStyleTest.java#L29) |
| 색상 모드·셀 크기별 일반 칸의 기존 렌더링 유지 | [BlockRendererTest.ordinaryCellsKeepLegacyRenderingInEveryModeAndSize()](../src/test/java/ui/BlockRendererTest.java#L67) |
| 표시 칸의 문자와 나머지 칸의 원본 배경 유지 | [BlockRendererTest.attachedMarkersChangeOnlyMarkedCellAndKeepUnmarkedBackground()](../src/test/java/ui/BlockRendererTest.java#L79) |
| 낙하 블록·보드 저장 칸의 외형 일치 | [BlockRendererTest.objectAndStoredCellMatchAndPreserveLegacyBorder()](../src/test/java/ui/BlockRendererTest.java#L92) |
| 잘못된 인자·빈칸·범위 밖 칸은 그리지 않음 | [BlockRendererTest.invalidArgumentsEmptyAndOutOfBoundsCellsDrawNothing()](../src/test/java/ui/BlockRendererTest.java#L111) |
| 보드 좌표에 맞춰 블록 표시·보드 위쪽 칸 제외 | [BlockRendererTest.wholeBlockUsesBoardCoordinatesAndSkipsCellsAboveBoard()](../src/test/java/ui/BlockRendererTest.java#L137) |
| 렌더링 후 호출자의 Graphics 설정 유지 | [BlockRendererTest.renderingPreservesCallerGraphicsState()](../src/test/java/ui/BlockRendererTest.java#L148) |
| 회전한 아이템의 타입·문자 저장과 복원 | [ItemAppearanceResolverTest.occupiedCellsRoundTripWithoutLosingTypeOrSymbolAfterRotation()](../src/test/java/ui/ItemAppearanceResolverTest.java#L13) |
| 일반 칸의 기존 저장 값·부착 마커의 원본 스타일 유지 | [ItemAppearanceResolverTest.normalCellsKeepExistingValuesAndAttachedMarkersKeepSourceStyle()](../src/test/java/ui/ItemAppearanceResolverTest.java#L27) |
| Slow 모양 마커를 보드 저장 값으로 변환·문자 복원 | [ItemAppearanceResolverTest.slowMarkerSurvivesStoredCellConversionWithoutUsingShapeMarkerValue()](../src/test/java/ui/ItemAppearanceResolverTest.java#L41) |
| 기존 마커 저장 값 호환·잘못된 인코딩 값 거부 | [ItemAppearanceResolverTest.legacyMarkerIsReadableAndInvalidPackedValuesAreRejected()](../src/test/java/ui/ItemAppearanceResolverTest.java#L50) |

## 설정과 스코어보드

| 확인 범위 | 테스트 코드 | 실제 결과 |
|---|---|---|
| 설정·저장 | [AppSettingsTest](../src/test/java/menu/settings/AppSettingsTest.java), [SettingsScreenTest](../src/test/java/menu/screens/SettingsScreenTest.java) | 각각 11·8개 통과 |
| 게임 화면 정보 표시 | [GameHudTest](../src/test/java/menu/screens/GameHudTest.java) | 8개 통과 |
| 기록 파일·종료 화면 | [ScoreStorageTest](../src/test/java/storage/ScoreStorageTest.java), [GameOverScreenTest](../src/test/java/menu/screens/GameOverScreenTest.java) | 각각 6·10개 통과 |

[설정 안내](../README.md#설정과-접근성) · [기록 안내](../README.md#점수와-스코어보드) · 관련 PR [#65](https://github.com/skytree33157/Tetris/pull/65), [#75](https://github.com/skytree33157/Tetris/pull/75)

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 기본 설정 복원 | [AppSettingsTest.resetToDefaultsRestoresDefaultValues()](../src/test/java/menu/settings/AppSettingsTest.java#L44) |
| 변경한 설정 저장·불러오기 | [AppSettingsTest.saveAndLoadKeepsAllSettings()](../src/test/java/menu/settings/AppSettingsTest.java#L63) |
| 각 난이도의 저장·복원 | [AppSettingsTest.everyDifficultyCanBeSavedAndLoaded()](../src/test/java/menu/settings/AppSettingsTest.java#L82) |
| 저장 파일에 난이도가 없을 때 기본값 유지 | [AppSettingsTest.missingDifficultyKeyKeepsDefault()](../src/test/java/menu/settings/AppSettingsTest.java#L93) |
| 잘못된 설정값을 읽으면 기본값 복원 | [AppSettingsTest.brokenValueFallsBackToDefaults()](../src/test/java/menu/settings/AppSettingsTest.java#L120) |
| 난이도 선택 순환 | [SettingsScreenTest.difficultySelectionCyclesForwardAndBackwardAndWraps()](../src/test/java/menu/screens/SettingsScreenTest.java#L129) |
| 한글 이름과 기록 정보 저장·복원 | [ScoreStorageTest.savesAndLoadsKoreanRecord()](../src/test/java/storage/ScoreStorageTest.java#L20) |
| 여러 점수 기록 저장·복원 | [ScoreStorageTest.savesAndLoadsMultipleRecords()](../src/test/java/storage/ScoreStorageTest.java#L43) |
| 저장된 점수 기록 초기화 | [ScoreStorageTest.clearsSavedRecords()](../src/test/java/storage/ScoreStorageTest.java#L69) |
| 기존 기록을 유지하며 새 기록 추가 | [ScoreStorageTest.addsRecordWithoutLosingExistingRecords()](../src/test/java/storage/ScoreStorageTest.java#L87) |
| 기록 파일이 없을 때 빈 목록 반환 | [ScoreStorageTest.loadsEmptyListWhenFileDoesNotExist()](../src/test/java/storage/ScoreStorageTest.java#L120) |
| 잘못된 기록은 건너뛰고 유효한 기록 복원 | [ScoreStorageTest.skipsInvalidRecordsAndLoadsValidRecords()](../src/test/java/storage/ScoreStorageTest.java#L134) |
| 기록이 10개 미만일 때 새 기록 진입 허용 | [GameOverScreenTest.acceptsRecordWhenFewerThanTenRecordsExist()](../src/test/java/menu/screens/GameOverScreenTest.java#L31) |
| 10위 점수에 따른 기록 진입 판정 (99·100·101점, 3회) | [GameOverScreenTest.checksScoreAgainstTenthPlace()](../src/test/java/menu/screens/GameOverScreenTest.java#L50) |
| 난이도·모드별 조회와 점수 내림차순 정렬 | [GameOverScreenTest.selectsMatchingCategoryAndSortsByScoreDescending()](../src/test/java/menu/screens/GameOverScreenTest.java#L67) |
| 해당 카테고리 상위 10위 유지·다른 카테고리 보존 | [GameOverScreenTest.keepsOnlyTopTenInTheSelectedCategoryAndPreservesOtherCategories()](../src/test/java/menu/screens/GameOverScreenTest.java#L90) |
| 이름 입력값 정리(빈 값·쉼표는 PLAYER, 최대 10자) | [GameOverScreenTest.normalizesPlayerName()](../src/test/java/menu/screens/GameOverScreenTest.java#L117) |
| 기록 조회 난이도 순환·모드 전환 | [GameOverScreenTest.scoreViewDifficultyCyclesAndModeToggles()](../src/test/java/menu/screens/GameOverScreenTest.java#L126) |
| 최고 기록 갱신 판정 | [GameOverScreenTest.newBestRequiresPositiveScoreAboveFirstPlace()](../src/test/java/menu/screens/GameOverScreenTest.java#L174) |
| 경과 시간 mm:ss 표시 | [GameHudTest.formatsElapsedTimeAsMinutesAndSeconds()](../src/test/java/menu/screens/GameHudTest.java#L18) |
| 다음 레벨 진행률(블록·줄 중 큰 쪽) | [GameHudTest.levelProgressFollowsWhicheverCounterIsCloserToLevelUp()](../src/test/java/menu/screens/GameHudTest.java#L28) |
| 최고 레벨에서 진행률 100%·MAX 표시 | [GameHudTest.maxLevelShowsFullProgressAndMaxLabel()](../src/test/java/menu/screens/GameHudTest.java#L36) |
| 다음 레벨까지 남은 블록·줄 표시 | [GameHudTest.nextLevelTextShowsRemainingBlocksAndLines()](../src/test/java/menu/screens/GameHudTest.java#L42) |
| 콤보는 2연속부터 표시 | [GameHudTest.comboIsShownFromTwoInARow()](../src/test/java/menu/screens/GameHudTest.java#L48) |
| 조작 키 이름(방향키는 화살표) | [GameHudTest.arrowKeysUseSymbolsAndOtherKeysUseTheirNames()](../src/test/java/menu/screens/GameHudTest.java#L56) |
| 난이도 한글 표시 | [GameHudTest.difficultyLabelsAreKorean()](../src/test/java/menu/screens/GameHudTest.java#L65) |
| 같은 난이도·모드 기록 중 최고 점수 | [GameHudTest.bestScoreOnlyCountsTheSameDifficultyAndMode()](../src/test/java/menu/screens/GameHudTest.java#L72) |

## 보드와 기본 조작

**BoardTest 8개, GameControllerTest 12개, GameLoopTest 5개, GamePanelTest 6개 통과.** 보드·줄 삭제·조작·루프·패널 경로를 검사합니다. 고정·충돌 경로는 위 ActionControllerTest에서도 검사합니다.

[보드 테스트](../src/test/java/board/BoardTest.java) · [입력 테스트](../src/test/java/game/GameControllerTest.java) · [루프 테스트](../src/test/java/game/GameLoopTest.java) · [패널 테스트](../src/test/java/game/GamePanelTest.java)

이외 [TetrominoTest](../src/test/java/blocks/core/TetrominoTest.java) 3개, [AppStateManagerTest](../src/test/java/app/AppStateManagerTest.java) 2개도 통과했습니다. 

| 확인할 내용 | 테스트 메서드 |
|---|---|
| 20×10 보드 생성·초기화 | [BoardTest.createsAnEmptyTwentyByTenBoard()](../src/test/java/board/BoardTest.java#L22) |
| 벽·바닥·고정 블록 충돌 | [BoardTest.validatesWallsFloorAndOccupiedCells()](../src/test/java/board/BoardTest.java#L36) |
| 완성 행이 없을 때 빈 목록 반환 | [BoardTest.findFullRowsReturnsEmptyWhenNoFullRow()](../src/test/java/board/BoardTest.java#L59) |
| 보드를 변경하지 않고 완성 행만 탐색 | [BoardTest.findFullRowsFindsOnlyFullRowsWithoutClearing()](../src/test/java/board/BoardTest.java#L65) |
| 지정한 행 삭제·위쪽 행 하강 | [BoardTest.clearRowsRemovesGivenRowsAndShiftsDown()](../src/test/java/board/BoardTest.java#L73) |
| 완성 행 삭제·위쪽 행 하강 | [BoardTest.clearsOneFullLineAndShiftsRowsAboveItDown()](../src/test/java/board/BoardTest.java#L89) |
| 행 삭제마다 아이템 마커 집계 초기화 | [BoardTest.clearRowsResetsItemMarkerCounts()](../src/test/java/board/BoardTest.java#L100) |
| 폭발로 비워진 행 압축·위쪽 행 하강 | [BoardTest.bombAreaClearCollapsesRowsEmptiedByTheBlast()](../src/test/java/board/BoardTest.java#L110) |
| 설정 진입 중 일시정지·설정 종료 후 재개 | [GameControllerTest.openSettingsPausesWhileOpenAndResumesAfter()](../src/test/java/game/GameControllerTest.java#L85) |
| 설정 중 게임 종료 시 루프 재개 방지 | [GameControllerTest.doesNotResumeWhenShutdownDuringSettings()](../src/test/java/game/GameControllerTest.java#L96) |
| 일시정지 중 설정을 닫아도 정지 상태 유지 | [GameControllerTest.settingsFromPauseMenuKeepsPaused()](../src/test/java/game/GameControllerTest.java#L107) |
| ESC 짧게 입력으로 일시정지 메뉴 열기·닫기 | [GameControllerTest.shortEscapeTogglesPauseMenu()](../src/test/java/game/GameControllerTest.java#L117) |
| P 입력으로 일시정지·재개 | [GameControllerTest.pTogglesPause()](../src/test/java/game/GameControllerTest.java#L132) |
| 일시정지 중 이동 입력 무시 | [GameControllerTest.movementIgnoredWhilePaused()](../src/test/java/game/GameControllerTest.java#L146) |
| 키 입력 즉시 반영·250ms 응답 제한 | [GameControllerTest.movementKeyTakesEffectImmediatelyWithinTheInputResponseBudget()](../src/test/java/game/GameControllerTest.java#L156) |
| 하드드롭 키 입력 시 실제 이동 거리만큼 점수 지급 | [GameControllerTest.hardDropKeyAddsPointsForTheActualDropDistance()](../src/test/java/game/GameControllerTest.java#L167) |
| 게임 오버 후 ESC·P 입력 무시 | [GameControllerTest.escAndPIgnoredAfterGameOver()](../src/test/java/game/GameControllerTest.java#L177) |
| ESC 길게 누르기로 종료 동작 호출 | [GameControllerTest.holdingEscapeExitsInsteadOfPausing()](../src/test/java/game/GameControllerTest.java#L189) |
| 게임 루프 초기 상태·일시정지 전환 | [GameLoopTest.startsUnpausedAndCanTogglePause()](../src/test/java/game/GameLoopTest.java#L54) |
| 스레드 인터럽트 시 게임 루프 종료 | [GameLoopTest.runStopsWhenItsThreadIsInterrupted()](../src/test/java/game/GameLoopTest.java#L66) |
| 설정된 1초 주기 자동 하강 | [GameLoopTest.automaticallyDropsAtTheConfiguredOneSecondInterval()](../src/test/java/game/GameLoopTest.java#L79) |
| 일시정지 시 자동 하강 중지·재개 후 하강 | [GameLoopTest.pauseStopsAutomaticDropAndResumeRestartsIt()](../src/test/java/game/GameLoopTest.java#L99) |
| 게임 패널의 보드 크기·LCD 배경 초기화 | [GamePanelTest.constructorUsesBoardDimensionsAndLcdBackground()](../src/test/java/game/GamePanelTest.java#L90) |
| 고정 칸·현재 블록·격자 표시 | [GamePanelTest.paintDrawsFixedCellsCurrentBlockAndGridLines()](../src/test/java/game/GamePanelTest.java#L99) |
| 삭제 대상 행의 점멸·일반 표시 복귀 | [GamePanelTest.clearingRowsFlashAndReturnToNormalRendering()](../src/test/java/game/GamePanelTest.java#L118) |
| 셀 크기 변경 시 패널 크기 갱신 | [GamePanelTest.refreshCellSizeUpdatesPreferredSize()](../src/test/java/game/GamePanelTest.java#L141) |
| 7종 블록의 모양·채워진 칸 확인 | [TetrominoTest.sevenShapesHaveExpectedOccupiedCells()](../src/test/java/blocks/core/TetrominoTest.java#L10) |
| 7종 블록이 네 번 회전한 뒤 원래 모양으로 복귀 | [TetrominoTest.everyTetrominoReturnsToItsOriginalShapeAfterFourRotations()](../src/test/java/blocks/core/TetrominoTest.java#L30) |
| 기존 타입 값 호환·알 수 없는 값 거부 | [TetrominoTest.typeValuesKeepBoardCompatibilityAndRejectUnknownValues()](../src/test/java/blocks/core/TetrominoTest.java#L44) |
| 지정한 초기 화면 상태 유지 | [AppStateManagerTest.startsWithGivenState()](../src/test/java/app/AppStateManagerTest.java#L11) |
| 메뉴 상태 간 전환 | [AppStateManagerTest.transitionsBetweenMenuStates()](../src/test/java/app/AppStateManagerTest.java#L17) |

## 비기능 테스트

| 확인할 내용 | 테스트 클래스 / 메서드 |
| --- | --- |
| 실행 환경의 Java 버전 확인 | [EnvironmentTest.testJavaVersion()](../src/test/java/app/EnvironmentTest.java#L13) |
| 실행 환경의 시스템 메모리 확인 | [EnvironmentTest.testSystemMemory()](../src/test/java/app/EnvironmentTest.java#L20) |
| 실행 환경의 여유 디스크 공간 확인 | [EnvironmentTest.testFreeDiskSpace()](../src/test/java/app/EnvironmentTest.java#L36) |
| 난이도별 블록 생성 확률 검증 | [BlockFactoryTest.generatedBlocksFollowDifficultyProbabilities()](../src/test/java/blocks/core/BlockFactoryTest.java#L28), [BlockFactoryTest.publicFactoryUsesRequestedDifficulty()](../src/test/java/blocks/core/BlockFactoryTest.java#L41), [BlockFactoryTest.noArgumentFactoryPreservesNormalDistribution()](../src/test/java/blocks/core/BlockFactoryTest.java#L51) |
| 색상 모드마다 색상·패턴 구분 | [BlockStyleTest.sevenBlocksHaveDistinctColorsAndPatternsInEveryMode()](../src/test/java/blocks/style/BlockStyleTest.java#L11) |
| 블록의 1초 자동 하강 확인 | [GameLoopTest.automaticallyDropsAtTheConfiguredOneSecondInterval()](../src/test/java/game/GameLoopTest.java#L79) |
| 일시정지 시 하강이 멈추고 재개 시 다시 하강 | [GameLoopTest.pauseStopsAutomaticDropAndResumeRestartsIt()](../src/test/java/game/GameLoopTest.java#L99) |

## 3차 기능 검증

| 검증 항목 | 통과한 테스트와 확인한 동작 |
|---|---|
| 로컬 대전·화면 | [BattleMenuScreenTest](../src/test/java/menu/screens/BattleMenuScreenTest.java), [LocalBattleScreenTest](../src/test/java/menu/screens/LocalBattleScreenTest.java), [BattleIntegrationTest](../src/test/java/game/BattleIntegrationTest.java)에서 메뉴 전환, 2인 조작, 양쪽 루프의 일시정지와 재개를 확인했습니다. |
| 모드·종료·승패 | [BattleTimeLimitTest](../src/test/java/game/BattleTimeLimitTest.java), [BattleConcurrencyTest](../src/test/java/game/BattleConcurrencyTest.java), [BattleResultScreenTest](../src/test/java/menu/screens/BattleResultScreenTest.java), [LocalBattleSessionTest](../src/test/java/game/LocalBattleSessionTest.java)에서 3분 만료, 게임 오버, 한 번만 확정되는 결과와 스코어보드 미저장을 확인했습니다. |
| 공격 줄·대기열 | [BattleAttackTest](../src/test/java/game/BattleAttackTest.java), [BoardAttackTest](../src/test/java/board/BoardAttackTest.java), [AttackPreviewPanelTest](../src/test/java/game/AttackPreviewPanelTest.java)에서 2줄 이상 공격, 공격 모양, 10줄 상한, 다음 블록 전 삽입, 대기 줄 표시를 확인했습니다. |
| P2P 접속·동기화 | [P2PGameRunnerTest](../src/test/java/menu/P2PGameRunnerTest.java), [P2PGameSessionTest](../src/test/java/network/P2PGameSessionTest.java), [P2PBattleMessagesTest](../src/test/java/network/P2PBattleMessagesTest.java)에서 로컬 소켓으로 접속, 준비, 모드·상태·공격·결과 전달을 확인했습니다. |
| P2P 지연·단절·기록 | [ConnectionMonitorTest](../src/test/java/network/ConnectionMonitorTest.java), [RecentPeerStoreTest](../src/test/java/network/RecentPeerStoreTest.java)에서 지연·단절 판정과 최근 주소 저장을 확인했습니다. 두 PC 환경의 200ms 조건은 [네트워크 지연 측정 안내](network-latency.md)를 참고하세요. |
| 홀드·고스트 | [ActionControllerHoldTest](../src/test/java/game/ActionControllerHoldTest.java), [GhostProjectionTest](../src/test/java/game/GhostProjectionTest.java), [GhostProjectionItemTest](../src/test/java/game/GhostProjectionItemTest.java), [GamePanelGhostTest](../src/test/java/game/GamePanelGhostTest.java)에서 고정 전 홀드 제한, 아이템 보관, 착지 예측과 색상·크기별 표시를 확인했습니다. |
| 사운드·저장 경로 | [SoundManagerTest](../src/test/java/sound/SoundManagerTest.java), [SoundSynthTest](../src/test/java/sound/SoundSynthTest.java), [DataPathsTest](../src/test/java/storage/DataPathsTest.java)에서 장치 없는 사운드 테스트로 재생·일시정지·볼륨과 초기화 실패를 검증하고, 파형 생성과 개발·패키지 저장 경로를 확인했습니다. |

## 전체 테스트 메서드

기능별 표와 아래 목록을 합쳐 main의 테스트 메서드 351개에 연결합니다. 클래스 옆 숫자는 해당 클래스의 실제 실행 케이스 수입니다.

<details>
<summary>블록·보드·게임 조작</summary>

**[BlockStyleTest](../src/test/java/blocks/style/BlockStyleTest.java)** — 3개 통과

- [attackCellsAreGreyAndHaveNoItemSymbolInEveryMode()](../src/test/java/blocks/style/BlockStyleTest.java#L40)

**[ActionControllerHoldTest](../src/test/java/game/ActionControllerHoldTest.java)** — 8개 통과

- [firstHoldStoresCurrentAndUsesNextBlock()](../src/test/java/game/ActionControllerHoldTest.java#L54)
- [cannotHoldTwiceBeforeLocking()](../src/test/java/game/ActionControllerHoldTest.java#L66)
- [canSwapHeldBlockAfterLocking()](../src/test/java/game/ActionControllerHoldTest.java#L81)
- [heldItemKeepsInformationAndEffect()](../src/test/java/game/ActionControllerHoldTest.java#L109)

**[ActionControllerSoundTest](../src/test/java/game/ActionControllerSoundTest.java)** — 11개 통과

- [moveEmitsMove()](../src/test/java/game/ActionControllerSoundTest.java#L67)
- [blockedMoveIsSilent()](../src/test/java/game/ActionControllerSoundTest.java#L73)
- [rotateEmitsRotate()](../src/test/java/game/ActionControllerSoundTest.java#L84)
- [holdEmitsOnlyOnSuccess()](../src/test/java/game/ActionControllerSoundTest.java#L90)
- [hardDropEmitsDropThenLock()](../src/test/java/game/ActionControllerSoundTest.java#L99)
- [lineClearEmitsLineClear()](../src/test/java/game/ActionControllerSoundTest.java#L105)
- [softDropIsSilent()](../src/test/java/game/ActionControllerSoundTest.java#L113)
- [pausedControllerIsSilent()](../src/test/java/game/ActionControllerSoundTest.java#L119)
- [gameOverEmitsOnce()](../src/test/java/game/ActionControllerSoundTest.java#L128)
- [listenerExceptionDoesNotBreakGame()](../src/test/java/game/ActionControllerSoundTest.java#L144)
- [nullListenerIsIgnored()](../src/test/java/game/ActionControllerSoundTest.java#L150)

**[ActionControllerTest](../src/test/java/game/ActionControllerTest.java)** — 19개 통과

- [everyDeletionStartsItsOwnDisplayClock()](../src/test/java/game/ActionControllerTest.java#L32)
- [debugReplacesCurrentBlock()](../src/test/java/game/ActionControllerTest.java#L96)
- [debugReplaceIsRejectedAfterGameOver()](../src/test/java/game/ActionControllerTest.java#L105)

**[BlockPreviewPanelTest](../src/test/java/game/BlockPreviewPanelTest.java)** — 4개 통과

- [twoSnapshotPreviewsStayIndependentAndKeepItemSymbols()](../src/test/java/game/BlockPreviewPanelTest.java#L21)

**[GameControllerTest](../src/test/java/game/GameControllerTest.java)** — 12개 통과

- [holdKeyStoresCurrentBlock()](../src/test/java/game/GameControllerTest.java#L204)
- [holdKeyIsIgnoredWhilePaused()](../src/test/java/game/GameControllerTest.java#L215)

**[GameLoopTest](../src/test/java/game/GameLoopTest.java)** — 5개 통과

- [resumeUsesTheUnspentPartOfTheDropIntervalAndShutdownWakesTheLoop()](../src/test/java/game/GameLoopTest.java#L16)

**[GamePanelGhostTest](../src/test/java/game/GamePanelGhostTest.java)** — 12개 통과

- [showsOutlineAtLandingInEveryScreenSize()](../src/test/java/game/GamePanelGhostTest.java#L87)
- [showsGhostInEveryColorMode()](../src/test/java/game/GamePanelGhostTest.java#L110)
- [movingBlockUpdatesGhostAndClearsPreviousPosition()](../src/test/java/game/GamePanelGhostTest.java#L121)
- [hidesGhostAfterGameOverOrShutdown()](../src/test/java/game/GamePanelGhostTest.java#L138)
- [weightGhostMatchesOneHardDropWithoutRemovingObstacles()](../src/test/java/game/GamePanelGhostTest.java#L158)
- [legacyCurrentBlockSetterAlsoShowsGhost()](../src/test/java/game/GamePanelGhostTest.java#L184)

**[GamePanelTest](../src/test/java/game/GamePanelTest.java)** — 6개 통과

- [snapshotPaintIgnoresLaterBoardChanges()](../src/test/java/game/GamePanelTest.java#L22)
- [pausedDeletionPaintsTheSameFlashPhaseAcrossRefreshes()](../src/test/java/game/GamePanelTest.java#L42)

**[GameStateManagerTest](../src/test/java/game/GameStateManagerTest.java)** — 12개 통과

- [debugLevelIsClamped()](../src/test/java/game/GameStateManagerTest.java#L143)
- [debugDropSpeedIsClamped()](../src/test/java/game/GameStateManagerTest.java#L152)

**[GhostProjectionItemTest](../src/test/java/game/GhostProjectionItemTest.java)** — 6개 통과

- [projectionMatchesItemLandingWithoutChangingGame()](../src/test/java/game/GhostProjectionItemTest.java#L50)
- [weightProjectionMatchesEachHardDropUntilItLocks()](../src/test/java/game/GhostProjectionItemTest.java#L123)

**[GhostProjectionTest](../src/test/java/game/GhostProjectionTest.java)** — 11개 통과

- [projectionMatchesHardDropInEveryRotation()](../src/test/java/game/GhostProjectionTest.java#L45)
- [emptyBoardLandingIgnoresEmptyShapePadding()](../src/test/java/game/GhostProjectionTest.java#L99)
- [projectionDoesNotChangeBoardBlockOrScore()](../src/test/java/game/GhostProjectionTest.java#L119)
- [returnsNoGhostWithoutOccupiedCells()](../src/test/java/game/GhostProjectionTest.java#L173)
- [returnsNoGhostWhenCurrentPositionAlreadyCollides()](../src/test/java/game/GhostProjectionTest.java#L192)

**[BlockRendererTest](../src/test/java/ui/BlockRendererTest.java)** — 7개 통과

- [copiedBlocksRenderExactlyLikeLiveBlocksIncludingItemsInEveryColorMode()](../src/test/java/ui/BlockRendererTest.java#L41)

</details>

<details>
<summary>대전·네트워크</summary>

**[BoardAttackTest](../src/test/java/board/BoardAttackTest.java)** — 5개 통과

- [insertsRowsAtBottomInOrderAndCopiesCells()](../src/test/java/board/BoardAttackTest.java#L10)
- [reportsOccupiedCellsPushedOutOfTheArray()](../src/test/java/board/BoardAttackTest.java#L24)
- [rejectsInvalidBatchBeforeChangingBoard()](../src/test/java/board/BoardAttackTest.java#L31)
- [partialBombDamageIsNotRowDeletionButEmptiedRowsAre()](../src/test/java/board/BoardAttackTest.java#L43)
- [perfectClearRequiresEveryRowToBeEmpty()](../src/test/java/board/BoardAttackTest.java#L55)

**[AttackPreviewPanelTest](../src/test/java/game/AttackPreviewPanelTest.java)** — 2개 통과

- [showsPendingRowsAndClearsWhenApplied()](../src/test/java/game/AttackPreviewPanelTest.java#L16)
- [paintsEmptyPartialAndFullQueueWithoutError()](../src/test/java/game/AttackPreviewPanelTest.java#L31)

**[BattleAttackTest](../src/test/java/game/BattleAttackTest.java)** — 18개 통과

- [doubleClearProducesRowsWithOnlyTheLockingBlocksCellsRemoved()](../src/test/java/game/BattleAttackTest.java#L40)
- [singleClearsFromDifferentLocksDoNotAccumulateIntoAnAttack()](../src/test/java/game/BattleAttackTest.java#L57)
- [tShapeDoesNotEraseTheEmptyCornersOfItsBoundingBox()](../src/test/java/game/BattleAttackTest.java#L79)
- [itemForcedRowAndCompletedRowCountTogetherWithoutDoubleCounting()](../src/test/java/game/BattleAttackTest.java#L95)
- [bombDestructionDoesNotGenerateAttackRows()](../src/test/java/game/BattleAttackTest.java#L111)
- [bombDoesNotAttackEvenWhenAnExistingFullRowAlsoClears()](../src/test/java/game/BattleAttackTest.java#L138)
- [emptyLAttackRowIsSentQueuedAndPushesTheReceiverUp()](../src/test/java/game/BattleAttackTest.java#L156)
- [clearingMoreThanFourReceivedRowsDoesNotBreakTheLock()](../src/test/java/game/BattleAttackTest.java#L188)
- [animationPublishesOnlyAfterCompletionAndShutdownCancelsIt()](../src/test/java/game/BattleAttackTest.java#L204)
- [opponentsLossCancelsPendingClearWithoutChangingBoardOrScore()](../src/test/java/game/BattleAttackTest.java#L216)
- [pausedAnimationDoesNotPublishOrApplyQueuedRowsUntilResumed()](../src/test/java/game/BattleAttackTest.java#L235)
- [fourLineClearSendsFourRows()](../src/test/java/game/BattleAttackTest.java#L253)
- [invalidAttackBatchDoesNotPartiallyFillTheQueue()](../src/test/java/game/BattleAttackTest.java#L265)
- [queueDropsBottomRowsToMakeRoomAndCopiesBothInputAndPreview()](../src/test/java/game/BattleAttackTest.java#L278)
- [incomingRowsWaitForLockAndAreInsertedBeforeNextSpawn()](../src/test/java/game/BattleAttackTest.java#L300)
- [incomingRowsCanTopOutThePlayerBeforeNextBlockIsSpawned()](../src/test/java/game/BattleAttackTest.java#L317)
- [localRoutingWorksWithoutSocketsOrAnOutgoingDuplicate()](../src/test/java/game/BattleAttackTest.java#L332)
- [simultaneousAttacksAndTerminationDoNotDeadlock()](../src/test/java/game/BattleAttackTest.java#L344)

**[BattleConcurrencyTest](../src/test/java/game/BattleConcurrencyTest.java)** — 13개 통과

- [terminationStopsGameLoopsAndTimer()](../src/test/java/game/BattleConcurrencyTest.java#L28)
- [pauseLongerThanLimitThenResumeFinishesNormally()](../src/test/java/game/BattleConcurrencyTest.java#L58)
- [timeoutAndTopOutRaceKeepsExactlyOneResult()](../src/test/java/game/BattleConcurrencyTest.java#L100)

**[BattleControllerTest](../src/test/java/game/BattleControllerTest.java)** — 8개 통과

- [eitherPlayersLossStopsBothAndResultIsFinal()](../src/test/java/game/BattleControllerTest.java#L14)
- [timeLimitSupportsEitherWinnerAndDraw()](../src/test/java/game/BattleControllerTest.java#L44)
- [initialSpawnCollisionIsReportedWhenMatchStarts()](../src/test/java/game/BattleControllerTest.java#L64)
- [bothInitialCollisionsAreADraw()](../src/test/java/game/BattleControllerTest.java#L74)
- [closingBeforeStartCancelsAndRejectsFuturePlay()](../src/test/java/game/BattleControllerTest.java#L86)
- [remoteAttackCopiesInputAndEveryRead()](../src/test/java/game/BattleControllerTest.java#L99)
- [p2pReplicaReportsLocalLossButWaitsForServersFinalResult()](../src/test/java/game/BattleControllerTest.java#L110)
- [authorityCannotBeOverwrittenByRemoteResult()](../src/test/java/game/BattleControllerTest.java#L130)

**[BattleIntegrationTest](../src/test/java/game/BattleIntegrationTest.java)** — 9개 통과

- [bothRealDropThreadsPauseResumeAndExitTogether()](../src/test/java/game/BattleIntegrationTest.java#L23)
- [pauseCycleCannotSlipBetweenHeldInputValidationAndMovement()](../src/test/java/game/BattleIntegrationTest.java#L66)
- [pauseIsSharedIdempotentAndCannotReviveAFinishedMatch()](../src/test/java/game/BattleIntegrationTest.java#L129)
- [viewIsDetachedAndBothPlayersAreAvailableInOneMatchSnapshot()](../src/test/java/game/BattleIntegrationTest.java#L165)
- [pausedDeletionFreezesItsDisplayTimeAndResumesExactlyOneAttack()](../src/test/java/game/BattleIntegrationTest.java#L192)
- [twoKeyProfilesCoexistAndPauseDiscardsBothHeldInputs()](../src/test/java/game/BattleIntegrationTest.java#L223)
- [settingsPausesBothAndRestoresThePreviousMatchState()](../src/test/java/game/BattleIntegrationTest.java#L275)
- [externalQuickPauseAndResumeDiscardHeldKeysOnBothPlayers()](../src/test/java/game/BattleIntegrationTest.java#L305)
- [conflictingBindingsDoNotOverwriteOrRemoveTheFirstPlayer()](../src/test/java/game/BattleIntegrationTest.java#L352)

**[BattleSettingsTest](../src/test/java/game/BattleSettingsTest.java)** — 19개 통과

- [detectsTimeLimitBoundary()](../src/test/java/game/BattleSettingsTest.java#L20)
- [untimedModesDoNotExpire()](../src/test/java/game/BattleSettingsTest.java#L32)
- [mapsBattleModeToGameMode()](../src/test/java/game/BattleSettingsTest.java#L44)
- [rejectsInvalidTimeLimit()](../src/test/java/game/BattleSettingsTest.java#L64)
- [rejectsMissingMode()](../src/test/java/game/BattleSettingsTest.java#L72)
- [calculatesRemainingTime()](../src/test/java/game/BattleSettingsTest.java#L86)

**[BattleTimeLimitTest](../src/test/java/game/BattleTimeLimitTest.java)** — 6개 통과

- [finishesOnlyWhenTimeLimitIsReached()](../src/test/java/game/BattleTimeLimitTest.java#L73)
- [untimedModesDoNotFinishByTime()](../src/test/java/game/BattleTimeLimitTest.java#L110)
- [doesNotFinishWhilePaused()](../src/test/java/game/BattleTimeLimitTest.java#L124)

**[BattleTimeLimitTimerTest](../src/test/java/game/BattleTimeLimitTimerTest.java)** — 3개 통과

- [timerAutomaticallyFinishesExpiredMatch()](../src/test/java/game/BattleTimeLimitTimerTest.java#L66)
- [closingTimerPreventsFurtherTimeLimitChecks()](../src/test/java/game/BattleTimeLimitTimerTest.java#L100)
- [cannotStartTimerBeforeMatchStarts()](../src/test/java/game/BattleTimeLimitTimerTest.java#L121)

**[LocalBattleSessionTest](../src/test/java/game/LocalBattleSessionTest.java)** — 12개 통과

- [appliesModeAndDifficultyToBothPlayers()](../src/test/java/game/LocalBattleSessionTest.java#L30)
- [closingRunningSessionStopsBothPlayers()](../src/test/java/game/LocalBattleSessionTest.java#L55)
- [timeLimitAutomaticallyEndsRunningSession()](../src/test/java/game/LocalBattleSessionTest.java#L88)
- [closingFinishedSessionKeepsTopOutResult()](../src/test/java/game/LocalBattleSessionTest.java#L121)
- [finishedMatchDoesNotChangeScoreboard()](../src/test/java/game/LocalBattleSessionTest.java#L156)

**[RemoteBoardPanelTest](../src/test/java/game/RemoteBoardPanelTest.java)** — 3개 통과

- [startsEmptyAndDrawsReceivedCells()](../src/test/java/game/RemoteBoardPanelTest.java#L18)
- [keepsLastBoardWhenStatusHasNoBoard()](../src/test/java/game/RemoteBoardPanelTest.java#L36)
- [ignoresNullStatus()](../src/test/java/game/RemoteBoardPanelTest.java#L47)

**[BattleModesTest](../src/test/java/menu/BattleModesTest.java)** — 2개 통과

- [choicesMapToBattleSettings()](../src/test/java/menu/BattleModesTest.java#L15)
- [labelsForResultScreen()](../src/test/java/menu/BattleModesTest.java#L35)

**[BattleResultTest](../src/test/java/menu/BattleResultTest.java)** — 8개 통과

- [iLoseWhenOnlyIToppedOut()](../src/test/java/menu/BattleResultTest.java#L16)
- [iWinWhenOnlyOpponentToppedOut()](../src/test/java/menu/BattleResultTest.java#L28)
- [bothToppedOutIsDraw()](../src/test/java/menu/BattleResultTest.java#L44)
- [missingRemoteStatusCountsAsEmptyOpponent()](../src/test/java/menu/BattleResultTest.java#L56)
- [localBattleHeadlineUsesPlayerNames()](../src/test/java/menu/BattleResultTest.java#L65)
- [timeUpUsesConfirmedScores()](../src/test/java/menu/BattleResultTest.java#L75)
- [localTimeUpNamesTheWinner()](../src/test/java/menu/BattleResultTest.java#L97)
- [sideCellsAreCopiedAndConvertibleToStatus()](../src/test/java/menu/BattleResultTest.java#L109)

**[P2PGameControllerTest](../src/test/java/menu/P2PGameControllerTest.java)** — 1개 통과

- [notifyGameOverSendsFinalBoardToOpponent()](../src/test/java/menu/P2PGameControllerTest.java#L27)

**[P2PGameRunnerTest](../src/test/java/menu/P2PGameRunnerTest.java)** — 6개 통과

- [hostAndJoinConnectAndJoinerRemembersAddress()](../src/test/java/menu/P2PGameRunnerTest.java#L24)
- [joinerReadinessReachesHostWithoutStartingRound()](../src/test/java/menu/P2PGameRunnerTest.java#L46)
- [cancellingHostDoesNotReportFailureAndReleasesPort()](../src/test/java/menu/P2PGameRunnerTest.java#L77)
- [openingSecondRoomFailsWithBindException()](../src/test/java/menu/P2PGameRunnerTest.java#L93)
- [joinWithoutHostReportsFailure()](../src/test/java/menu/P2PGameRunnerTest.java#L107)
- [describesCommonFailures()](../src/test/java/menu/P2PGameRunnerTest.java#L117)

**[BattleMenuScreenTest](../src/test/java/menu/screens/BattleMenuScreenTest.java)** — 6개 통과

- [everyItemIsEnabled()](../src/test/java/menu/screens/BattleMenuScreenTest.java#L22)
- [navigationStartsAtLocalBattleAndWraps()](../src/test/java/menu/screens/BattleMenuScreenTest.java#L30)
- [enterOnLocalBattleOpensLocalSetup()](../src/test/java/menu/screens/BattleMenuScreenTest.java#L38)
- [upFromFirstItemWrapsToBackAndEnterReturnsToStart()](../src/test/java/menu/screens/BattleMenuScreenTest.java#L51)
- [escapeReturnsToStartMenu()](../src/test/java/menu/screens/BattleMenuScreenTest.java#L64)
- [closingWindowReturnsToStartMenu()](../src/test/java/menu/screens/BattleMenuScreenTest.java#L76)

**[BattleResultScreenTest](../src/test/java/menu/screens/BattleResultScreenTest.java)** — 7개 통과

- [selectionWrapsBetweenTwoButtons()](../src/test/java/menu/screens/BattleResultScreenTest.java#L23)
- [localEnterOnDefaultOpensBattleMenu()](../src/test/java/menu/screens/BattleResultScreenTest.java#L33)
- [localRightThenEnterOpensStartMenu()](../src/test/java/menu/screens/BattleResultScreenTest.java#L47)
- [localEscapeOpensBattleMenu()](../src/test/java/menu/screens/BattleResultScreenTest.java#L60)
- [p2pLobbyButtonRunsLobbyCallbackWithoutOpeningFrame()](../src/test/java/menu/screens/BattleResultScreenTest.java#L72)
- [p2pBattleMenuButtonLeavesSessionThenOpensBattleMenu()](../src/test/java/menu/screens/BattleResultScreenTest.java#L88)
- [p2pEscapeReturnsToLobbyWithoutLeaving()](../src/test/java/menu/screens/BattleResultScreenTest.java#L105)

**[LocalBattleScreenTest](../src/test/java/menu/screens/LocalBattleScreenTest.java)** — 4개 통과

- [matchOutcomeMapsToLeftRight()](../src/test/java/menu/screens/LocalBattleScreenTest.java#L18)
- [sideDropsHiddenRows()](../src/test/java/menu/screens/LocalBattleScreenTest.java#L28)
- [cellSizeFitsTwoBoardsOnScreen()](../src/test/java/menu/screens/LocalBattleScreenTest.java#L49)
- [setupMenuListsEveryModeThenBack()](../src/test/java/menu/screens/LocalBattleScreenTest.java#L60)

**[P2PHostScreenTest](../src/test/java/menu/screens/P2PHostScreenTest.java)** — 1개 통과

- [modeKeysCycleWithoutOpeningRoom()](../src/test/java/menu/screens/P2PHostScreenTest.java#L25)

**[ConnectionMonitorTest](../src/test/java/network/ConnectionMonitorTest.java)** — 11개 통과

- [testConnectedState()](../src/test/java/network/ConnectionMonitorTest.java#L68)
- [testLatencyDetection()](../src/test/java/network/ConnectionMonitorTest.java#L80)
- [testRecoveryFromLatency()](../src/test/java/network/ConnectionMonitorTest.java#L95)
- [testDisconnectionDetection()](../src/test/java/network/ConnectionMonitorTest.java#L116)
- [testDisconnectedCallbackOnce()](../src/test/java/network/ConnectionMonitorTest.java#L131)
- [testNoLatencyBeforeThreshold()](../src/test/java/network/ConnectionMonitorTest.java#L151)
- [testNoDisconnectionBeforeThreshold()](../src/test/java/network/ConnectionMonitorTest.java#L166)
- [testReset()](../src/test/java/network/ConnectionMonitorTest.java#L182)
- [testStateTransitions()](../src/test/java/network/ConnectionMonitorTest.java#L202)
- [testLatencyThresholdExact()](../src/test/java/network/ConnectionMonitorTest.java#L231)
- [testDisconnectionThresholdExact()](../src/test/java/network/ConnectionMonitorTest.java#L244)

**[GameStatusCaptureTest](../src/test/java/network/GameStatusCaptureTest.java)** — 3개 통과

- [captureUsesVisibleBoardSizeAndCurrentStatistics()](../src/test/java/network/GameStatusCaptureTest.java#L35)
- [captureIncludesFixedCells()](../src/test/java/network/GameStatusCaptureTest.java#L47)
- [captureOverlaysFallingBlockLikeTheLocalScreen()](../src/test/java/network/GameStatusCaptureTest.java#L60)

**[GameStatusTest](../src/test/java/network/GameStatusTest.java)** — 7개 통과

- [carriesPlayerStatisticsAndGameOverState()](../src/test/java/network/GameStatusTest.java#L19)
- [rejectsInvalidPlayerStatistics()](../src/test/java/network/GameStatusTest.java#L30)
- [composeDropsHiddenRowsAndOverlaysFallingBlock()](../src/test/java/network/GameStatusTest.java#L38)
- [writeAndReadKeepBoard()](../src/test/java/network/GameStatusTest.java#L55)
- [statusWithoutBoardRoundTrips()](../src/test/java/network/GameStatusTest.java#L70)
- [rejectsInvalidBoardShapes()](../src/test/java/network/GameStatusTest.java#L78)
- [cellsAreDefensivelyCopied()](../src/test/java/network/GameStatusTest.java#L97)

**[LocalAddressesTest](../src/test/java/network/LocalAddressesTest.java)** — 2개 통과

- [returnsOnlySiteLocalIPv4WithoutLoopback()](../src/test/java/network/LocalAddressesTest.java#L11)
- [detectsVirtualAdapterNames()](../src/test/java/network/LocalAddressesTest.java#L23)

**[P2PBattleMessagesTest](../src/test/java/network/P2PBattleMessagesTest.java)** — 2개 통과

- [timeLimitAttackRowsAndTimeUpReachTheOtherSide()](../src/test/java/network/P2PBattleMessagesTest.java#L24)
- [timeLimitDefaultsToNoneAndRejectsInvalidValues()](../src/test/java/network/P2PBattleMessagesTest.java#L103)

**[P2PGameSessionTest](../src/test/java/network/P2PGameSessionTest.java)** — 4개 통과

- [synchronizesServerModeReadinessPlayerStatusAndRoundCompletion()](../src/test/java/network/P2PGameSessionTest.java#L22)
- [deliversAttackRowsToRemotePeerAndRejectsMalformedRows()](../src/test/java/network/P2PGameSessionTest.java#L137)
- [hostInvitationCanBeClosedWhileWaitingForAClient()](../src/test/java/network/P2PGameSessionTest.java#L188)
- [reportsDisconnectWhenPeerEndsTheConnection()](../src/test/java/network/P2PGameSessionTest.java#L210)

**[RecentPeerStoreTest](../src/test/java/network/RecentPeerStoreTest.java)** — 2개 통과

- [remembersMostRecentUniqueAddressesUpToLimit()](../src/test/java/network/RecentPeerStoreTest.java#L16)
- [missingHistoryFileMeansNoRecentAddresses()](../src/test/java/network/RecentPeerStoreTest.java#L34)

</details>

<details>
<summary>메뉴·설정·사운드·저장</summary>

**[DebugPanelTest](../src/test/java/menu/screens/DebugPanelTest.java)** — 1개 통과

- [panelStartsHiddenAndSyncsSliderValuesFromGame()](../src/test/java/menu/screens/DebugPanelTest.java#L41)

**[GameOverScreenTest](../src/test/java/menu/screens/GameOverScreenTest.java)** — 10개 통과

- [arrowKeysMoveMenuSelectionAndCycleViewFilters()](../src/test/java/menu/screens/GameOverScreenTest.java#L142)

**[GameScreenTest](../src/test/java/menu/screens/GameScreenTest.java)** — 2개 통과

- [renderTickUpdatesSnapshotWithoutFinishingNewGame()](../src/test/java/menu/screens/GameScreenTest.java#L31)
- [roundResultIsIgnoredInSinglePlayer()](../src/test/java/menu/screens/GameScreenTest.java#L41)

**[ScoreboardScreenTest](../src/test/java/menu/screens/ScoreboardScreenTest.java)** — 1개 통과

- [filterKeysChangeCategoryWithoutLeavingScreen()](../src/test/java/menu/screens/ScoreboardScreenTest.java#L25)

**[SettingsScreenTest](../src/test/java/menu/screens/SettingsScreenTest.java)** — 8개 통과

- [rightAndLeftOnScreenSizeRowCycleAndWrap()](../src/test/java/menu/screens/SettingsScreenTest.java#L41)
- [downMovesSelectionToColorModeRow()](../src/test/java/menu/screens/SettingsScreenTest.java#L56)
- [upFromFirstRowWrapsToLastRowWithoutChangingValues()](../src/test/java/menu/screens/SettingsScreenTest.java#L67)
- [escapeDuringRebindCancelsWithoutChangingKeys()](../src/test/java/menu/screens/SettingsScreenTest.java#L75)
- [completingAllRebindStepsStoresEveryNewKey()](../src/test/java/menu/screens/SettingsScreenTest.java#L84)
- [pressingPDuringRebindIsRejectedAndKeepsStep()](../src/test/java/menu/screens/SettingsScreenTest.java#L98)
- [escapeOutsideRebindRunsCloseCallback()](../src/test/java/menu/screens/SettingsScreenTest.java#L107)

**[StartMenuScreenTest](../src/test/java/menu/screens/StartMenuScreenTest.java)** — 2개 통과

- [arrowKeysMoveSelectionAndWrapAround()](../src/test/java/menu/screens/StartMenuScreenTest.java#L25)
- [otherKeysDoNotChangeSelection()](../src/test/java/menu/screens/StartMenuScreenTest.java#L46)

**[AppSettingsTest](../src/test/java/menu/settings/AppSettingsTest.java)** — 11개 통과

- [removedTfseColorModeFallsBackToNormalAndKeepsOtherSettings()](../src/test/java/menu/settings/AppSettingsTest.java#L103)
- [missingHoldKeyUsesAvailableLetterKey()](../src/test/java/menu/settings/AppSettingsTest.java#L130)
- [soundDefaults()](../src/test/java/menu/settings/AppSettingsTest.java#L147)
- [volumeIsClamped()](../src/test/java/menu/settings/AppSettingsTest.java#L156)
- [soundSettingsSaveAndLoad()](../src/test/java/menu/settings/AppSettingsTest.java#L164)
- [missingSoundKeysKeepDefaults()](../src/test/java/menu/settings/AppSettingsTest.java#L181)

**[SoundManagerTest](../src/test/java/sound/SoundManagerTest.java)** — 9개 통과

- [unavailableDeviceKeepsPlaybackSilent()](../src/test/java/sound/SoundManagerTest.java#L54)
- [startAndStopBgm()](../src/test/java/sound/SoundManagerTest.java#L80)
- [ensureBgmStartsOnlyWhenStopped()](../src/test/java/sound/SoundManagerTest.java#L93)
- [pausedBgmResumesAtTheSamePosition()](../src/test/java/sound/SoundManagerTest.java#L105)
- [effectsRotateThroughThePoolAndUseTheConfiguredVolume()](../src/test/java/sound/SoundManagerTest.java#L122)
- [disabledSoundDoesNotStartBgm()](../src/test/java/sound/SoundManagerTest.java#L148)
- [resumeWithoutStartDoesNothing()](../src/test/java/sound/SoundManagerTest.java#L157)
- [volumeToDecibel()](../src/test/java/sound/SoundManagerTest.java#L164)
- [applySettingsFollowsSoundToggle()](../src/test/java/sound/SoundManagerTest.java#L172)

**[SoundSynthTest](../src/test/java/sound/SoundSynthTest.java)** — 20개 통과

- [toneLengthMatchesDuration()](../src/test/java/sound/SoundSynthTest.java#L14)
- [toneStaysWithinVolume()](../src/test/java/sound/SoundSynthTest.java#L21)
- [restIsSilent()](../src/test/java/sound/SoundSynthTest.java#L29)
- [toneStartsFromSilence()](../src/test/java/sound/SoundSynthTest.java#L37)
- [sequenceConcatenatesNotes()](../src/test/java/sound/SoundSynthTest.java#L43)
- [mixClipsAndUsesLongerLength()](../src/test/java/sound/SoundSynthTest.java#L50)
- [midiToFrequency()](../src/test/java/sound/SoundSynthTest.java#L61)
- [everyEventHasSound()](../src/test/java/sound/SoundSynthTest.java#L69)
- [bgmLoopIsFourBars()](../src/test/java/sound/SoundSynthTest.java#L74)

**[DataPathsTest](../src/test/java/storage/DataPathsTest.java)** — 5개 통과

- [dataDirOverrideIsUsedAndCreated()](../src/test/java/storage/DataPathsTest.java#L48)
- [overrideTakesPriorityOverJpackagePath()](../src/test/java/storage/DataPathsTest.java#L59)
- [blankOverrideIsIgnored()](../src/test/java/storage/DataPathsTest.java#L68)
- [jpackageAppPathUsesDataFolderNextToExe()](../src/test/java/storage/DataPathsTest.java#L77)
- [settingsAndScoresFilesAreInsideDataDir()](../src/test/java/storage/DataPathsTest.java#L89)

</details>

## CHALLENGE 실행 결과

[CHALLENGE db630fc](https://github.com/skytree33157/Tetris/commit/db630fc0606f3b9ba8afbd3ceeb166bdaffec033)에서 65개 클래스, **464개 케이스 전체 통과**(실패·오류·건너뜀 0)했습니다.

- 컴퓨터 대전 모드·조작·일시정지·재경기 — [ComputerBattleIntegrationTest](https://github.com/skytree33157/Tetris/blob/db630fc0606f3b9ba8afbd3ceeb166bdaffec033/src/test/java/game/ComputerBattleIntegrationTest.java) · [ComputerBattleScreenTest](https://github.com/skytree33157/Tetris/blob/db630fc0606f3b9ba8afbd3ceeb166bdaffec033/src/test/java/menu/screens/ComputerBattleScreenTest.java)
- 대기실·경기 중 채팅 — [RoomChatTest](https://github.com/skytree33157/Tetris/blob/db630fc0606f3b9ba8afbd3ceeb166bdaffec033/src/test/java/network/RoomChatTest.java)
- 다인 대전의 준비·승패·온라인 봇 — [RoomReadyCancelTest](https://github.com/skytree33157/Tetris/blob/db630fc0606f3b9ba8afbd3ceeb166bdaffec033/src/test/java/network/RoomReadyCancelTest.java) · [RoomRulesTest](https://github.com/skytree33157/Tetris/blob/db630fc0606f3b9ba8afbd3ceeb166bdaffec033/src/test/java/network/RoomRulesTest.java)

## 직접 실행하는 방법

JDK 21을 준비하고 프로젝트 루트의 PowerShell에서 실행합니다.

```powershell
.\gradlew.bat test jacocoTestReport jacocoTestCoverageVerification --rerun-tasks
```

- 개별 결과: `build/reports/tests/test/index.html`
- 커버리지 HTML: `build/reports/jacoco/test/html/index.html`
- 커버리지 XML: `build/reports/jacoco/test/jacocoTestReport.xml`
- 원본 XML·확률 표준 출력: `build/test-results/test/TEST-*.xml`

전체 보고서는 위 로컬 경로에 생성되며, 코드·테스트를 바꾼 뒤에는 다시 실행한 버전과 결과로 갱신합니다.
