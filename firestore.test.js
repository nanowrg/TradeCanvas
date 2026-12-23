const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
}

function futureTimestamp(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function buildValidPreferences(uid) {
  return {
    userId: uid,
    language: "es",
    preferRestPolling: false,
    webhookUrl: "",
    showGrid: true,
    showVolume: true,
    showCountdown: true,
    showLegendHud: true,
    crosshairMagnet: true,
    bullCandleColorHex: 0xfff4f4f6,
    bearCandleColorHex: 0xff7d818e,
    historyTargetBars: 5000,
    alertSoundEnabled: true,
    alertVibrateEnabled: true,
    backgroundAlertsEnabled: true,
    drawingColorHex: 0xfff4f4f6,
    fullScreenImmersive: true,
    isDarkMode: true,
    themePresetId: "DRACULA",
    accentColorHex: 0xffbd93f9,
    chartBgColorHex: 0xff282a36,
    chartSurfaceColorHex: 0xff313442,
    gridColorHex: 0xff44475a,
    subpaneHeightFraction: 0.28,
    chartType: "CANDLES",
    hiddenProviderIds: [],
    favoriteDrawingTools: ["HORIZONTAL_LINE", "TREND_LINE", "LONG_POSITION"],
    favoriteIndicatorIds: ["builtin_mew_evo_v4"],
    hiddenIndicatorIds: [],
    subpaneOrder: [],
    favoriteTimeframes: ["5m", "15m", "1h"],
    showWatermark: true,
    priceScaleMode: "LINEAR",
    invertPriceAxis: false,
    hideAllDrawings: false,
    lockAllDrawings: false,
    directDrawMode: false,
    drawingStrokeWidth: 2.5,
    drawingAngleSnap: false,
    showFloatingDrawingRail: true,
    recentDrawingTools: ["TREND_LINE"],
    magnetMode: "STRONG",
    customDrawingTemplates: [],
    customIndicatorTemplates: [],
    chartBoxSizingMode: "ATR",
    chartBoxAtrLength: 14,
    chartBoxFixedSize: 0.0,
    chartBoxReversalAmount: 3,
    chartLineBreakCount: 3,
    multiChartEnabled: false,
    syncDrawingsBySymbol: true,
    secondaryProviderId: "SIMPLEFX",
    secondarySymbol: "US500",
    secondaryTimeframe: "1h",
    activeWatchlistGroupId: "list_crypto",
    textColorHex: 0,
    fontFamilyId: "DEFAULT",
    iconPackId: "MATERIAL_EXPRESSIVE",
    autoSaveIntervalMinutes: 15,
    floatingRailHorizontal: false,
    floatingRailOffsetX: 0,
    floatingRailOffsetY: 0,
    posProfitColorHex: 0,
    posLossColorHex: 0,
    posEntryColorHex: 0,
    customTimeframes: [],
    watchlistShowDescriptions: true,
    watchlistShowLogos: true,
    watchlistShowFlags: true,
    watchlistCompactChange: false,
    appFontScale: 1.0,
    chartFontScale: 1.0,
    updatedAtMs: Date.now(),
    updatedAt: pastTimestamp(),
  };
}

let testEnv;

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function dbFor(uid, emailVerified = true) {
  if (!uid) return testEnv.unauthenticatedContext().firestore();
  return testEnv
    .authenticatedContext(uid, { email_verified: emailVerified })
    .firestore();
}

test("unauthenticated users cannot read or write any user collection", async () => {
  const unauth = dbFor(null);
  await assertFails(unauth.doc(`users/${ALICE_UID}`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}/sync_docs/preferences`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(buildValidPreferences(ALICE_UID))
  );
  await assertFails(unauth.collection(`users/${ALICE_UID}/drawings`).get());

  const unverified = dbFor(ALICE_UID, false);
  await assertFails(unverified.doc(`users/${ALICE_UID}`).get());
  await assertFails(
    unverified.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(buildValidPreferences(ALICE_UID))
  );
});

test("owner can create, update, and read their root profile doc, while immutable fields are enforced", async () => {
  const alice = dbFor(ALICE_UID);
  const createdAt = pastTimestamp(5000);
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      lastSyncAtMs: Date.now(),
      createdAt,
      updatedAt: pastTimestamp(1000),
    })
  );

  await assertSucceeds(alice.doc(`users/${ALICE_UID}`).get());

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).update({
      lastSyncAtMs: Date.now(),
      updatedAt: pastTimestamp(500),
    })
  );

  await assertFails(
    alice.doc(`users/${ALICE_UID}`).update({
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(50),
    })
  );

  await assertFails(alice.collection("users").get());
});

test("cross-user reads and writes are denied across all sync collections", async () => {
  const alice = dbFor(ALICE_UID);
  const bob = dbFor(BOB_UID);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(buildValidPreferences(ALICE_UID))
  );

  await assertFails(bob.doc(`users/${ALICE_UID}/sync_docs/preferences`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(buildValidPreferences(BOB_UID))
  );
  await assertFails(bob.collection(`users/${ALICE_UID}/drawings`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/pine_scripts`).get());
});

test("preferences doc rejects spoofed userId, insecure webhook, unknown docId, and future timestamps", async () => {
  const alice = dbFor(ALICE_UID);

  await assertFails(
    alice.doc(`users/${ALICE_UID}/sync_docs/other_doc`).set(buildValidPreferences(ALICE_UID))
  );

  const badWebhook = buildValidPreferences(ALICE_UID);
  badWebhook.webhookUrl = "http://insecure.example.com/hook";
  await assertFails(alice.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(badWebhook));

  const okWebhook = buildValidPreferences(ALICE_UID);
  okWebhook.webhookUrl = "https://hooks.example.com/tradecanvas";
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(okWebhook));

  const futurePrefs = buildValidPreferences(ALICE_UID);
  futurePrefs.updatedAt = futureTimestamp();
  await assertFails(alice.doc(`users/${ALICE_UID}/sync_docs/preferences`).set(futurePrefs));
});

test("watchlist items, groups, drawings, pine scripts, alert rules, and custom providers work for owner and reject invalid writes", async () => {
  const alice = dbFor(ALICE_UID);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/watchlist_items/SIMPLEFX__US500`).set({
      userId: ALICE_UID,
      exchange: "SIMPLEFX",
      symbol: "US500",
      displayName: "US500",
      description: "SimpleFX S&P 500",
      assetClass: "INDEX",
      timezone: "America/New_York",
      minTick: 0.25,
      isFavorite: true,
      sortOrder: 10,
      deleted: false,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/watchlist_groups/list_indices`).set({
      userId: ALICE_UID,
      name: "Indices NY",
      colorHex: 0xff2962ff,
      sortOrder: 1,
      items: [{ exchange: "SIMPLEFX", symbol: "US500", sortOrder: 0 }],
      deleted: false,
      createdAtMs: 1700000000000,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/drawings/draw_abc_1`).set({
      userId: ALICE_UID,
      exchange: "SIMPLEFX",
      symbol: "US500",
      toolType: "TREND_LINE",
      timeMs1: 1700000000000,
      price1: 5800.5,
      timeMs2: 1700003600000,
      price2: 5820.25,
      timeMs3: 0,
      price3: 0.0,
      colorHex: 0xffccff00,
      strokeWidth: 2.5,
      lineStyle: "SOLID",
      labelText: "Support",
      isLocked: false,
      paneId: "main",
      zOrder: 1,
      points: [{ t: 1700000000000, p: 5800.5 }],
      styleConfig: { extendRight: true },
      timeframeVisibility: [],
      deleted: false,
      createdAtMs: 1700000000000,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/pine_scripts/custom_1`).set({
      userId: ALICE_UID,
      title: "EMA Trend",
      sourceCode: "//@version=6\nindicator('EMA Trend')\nplot(ta.ema(close, 20))",
      isBuiltIn: false,
      isActive: true,
      inputOverrides: { len: 20 },
      deleted: false,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/alert_rules/rule_sig_1`).set({
      userId: ALICE_UID,
      exchange: "SIMPLEFX",
      symbol: "US500",
      conditionType: "SCRIPT_SIGNAL",
      signalName: "BUY",
      enabled: true,
      deleted: false,
      createdAtMs: 1700000000000,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  const okProvider = {
    userId: ALICE_UID,
    name: "My Feed",
    shortName: "MYFEED",
    defaultAssetClass: "CRYPTO",
    baseUrl: "https://api.example.com",
    candlesPath: "/candles",
    authMode: "NONE",
    authParamName: "",
    tf1m: "1m",
    tf5m: "5m",
    tf15m: "15m",
    tf1h: "1h",
    tf4h: "4h",
    tf1d: "1d",
    dataArrayPath: "data",
    timestampField: "0",
    openField: "1",
    highField: "2",
    lowField: "3",
    closeField: "4",
    volumeField: "5",
    timestampUnit: "MS",
    wsUrl: "",
    deleted: false,
    createdAtMs: 1700000000000,
    updatedAtMs: Date.now(),
    updatedAt: pastTimestamp(),
  };
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/custom_providers/my_feed`).set(okProvider));

  const insecureProvider = { ...okProvider, baseUrl: "http://api.example.com" };
  await assertFails(alice.doc(`users/${ALICE_UID}/custom_providers/bad_feed`).set(insecureProvider));

  await assertFails(
    alice.doc(`users/${ALICE_UID}/drawings/bad id`).set({
      userId: ALICE_UID,
    })
  );

  // Drawing styleConfig map cap (<= 50)
  const bigStyle = {};
  for (let i = 0; i < 51; i++) bigStyle[`k${i}`] = true;
  await assertFails(
    alice.doc(`users/${ALICE_UID}/drawings/draw_big_style`).set({
      userId: ALICE_UID,
      exchange: "SIMPLEFX",
      symbol: "US500",
      toolType: "TREND_LINE",
      timeMs1: 1700000000000,
      price1: 5800.5,
      timeMs2: 1700003600000,
      price2: 5820.25,
      timeMs3: 0,
      price3: 0.0,
      colorHex: 0xffccff00,
      strokeWidth: 2.5,
      lineStyle: "SOLID",
      labelText: "Big",
      isLocked: false,
      paneId: "main",
      zOrder: 1,
      points: [],
      styleConfig: bigStyle,
      timeframeVisibility: [],
      deleted: false,
      createdAtMs: 1700000000000,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  // Pine inputOverrides map cap (<= 200; Mew uses ~85+ inputs)
  const mewOverrides = {};
  for (let i = 0; i < 120; i++) mewOverrides[`in_${i}`] = i;
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/pine_scripts/builtin_mew_v1`).set({
      userId: ALICE_UID,
      title: "Mew",
      sourceCode: "",
      isBuiltIn: true,
      isActive: true,
      inputOverrides: mewOverrides,
      deleted: false,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );
  const tooManyOverrides = {};
  for (let i = 0; i < 201; i++) tooManyOverrides[`in_${i}`] = i;
  await assertFails(
    alice.doc(`users/${ALICE_UID}/pine_scripts/custom_too_big`).set({
      userId: ALICE_UID,
      title: "Huge",
      sourceCode: "",
      isBuiltIn: false,
      isActive: false,
      inputOverrides: tooManyOverrides,
      deleted: false,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );

  // Alert rule customMessage support (<= 300 chars)
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/alert_rules/rule_msg_ok`).set({
      userId: ALICE_UID,
      exchange: "SIMPLEFX",
      symbol: "US500",
      conditionType: "PRICE_ABOVE",
      thresholdPrice: 6000.0,
      customMessage: "Ruptura confirmada",
      enabled: true,
      deleted: false,
      createdAtMs: 1700000000000,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/alert_rules/rule_msg_too_long`).set({
      userId: ALICE_UID,
      exchange: "SIMPLEFX",
      symbol: "US500",
      conditionType: "PRICE_ABOVE",
      thresholdPrice: 6000.0,
      customMessage: "x".repeat(301),
      enabled: true,
      deleted: false,
      createdAtMs: 1700000000000,
      updatedAtMs: Date.now(),
      updatedAt: pastTimestamp(),
    })
  );
});
