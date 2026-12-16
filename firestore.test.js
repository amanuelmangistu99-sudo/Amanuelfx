const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "amanuelmangistu99@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("brokers").where("published", "==", true).get());
  await assertFails(unauth.collection("prop_firms").where("published", "==", true).get());
  await assertFails(unauth.collection("articles").where("published", "==", true).get());
  await assertFails(unauth.collection("calendar_events").where("published", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("site_settings").doc("main").get());
});

test("User profile isolation and role-escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 2000);

  // Alice can create her own member profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      displayName: "Alice Trader",
      role: "member",
      preferredTimezone: "UTC",
      accountCurrency: "USD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-escalate to admin
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot create profile with role=admin
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      displayName: "Bob",
      role: "admin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice can update allowed profile fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice FX",
      preferredTimezone: "America/New_York",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User watchlist and saved_articles ownership isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("EUR_USD").set({
      symbol: "EUR/USD",
      displayName: "Euro / US Dollar",
      category: "MAJOR",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_articles").doc("art_1").set({
      articleKey: "art_1",
      title: "Fed Holds Rates Steady",
      source: "Federal Reserve",
      category: "FED_MACRO",
      createdAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_articles").doc("art_1").delete()
  );
});

test("Bootstrapped email spoofing protection", async () => {
  const unverifiedSpoof = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(
    unverifiedSpoof.collection("brokers").doc("b_spoof").set({
      name: "Spoof Broker",
      description: "Fake",
      regulation: "None",
      platforms: "MT5",
      instruments: "FX",
      websiteUrl: "https://example.com",
      affiliateUrl: "https://example.com/?ref=1",
      featured: false,
      published: true,
      clickCount: 0,
      createdBy: "spoof_1",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Brokers & Prop Firms: admin CRUD, member published-only query, and click increment", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Admin creates published and unpublished brokers
  await assertSucceeds(
    adminDb.collection("brokers").doc("broker_pub").set({
      name: "Apex Liquidity",
      description: "Institutional ECN forex broker",
      regulation: "FCA, ASIC",
      platforms: "MT5, cTrader",
      instruments: "Forex, Metals, Indices",
      websiteUrl: "https://example.com",
      affiliateUrl: "https://example.com/?ref=xsychofx",
      featured: true,
      published: true,
      clickCount: 0,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("brokers").doc("broker_draft").set({
      name: "Draft Broker",
      description: "Not yet published",
      regulation: "Pending",
      platforms: "MT5",
      instruments: "Forex",
      websiteUrl: "https://example.com",
      affiliateUrl: "https://example.com/?ref=draft",
      featured: false,
      published: false,
      clickCount: 0,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user cannot create broker or read unpublished broker or run unfiltered list
  await assertFails(aliceDb.collection("brokers").get());
  await assertFails(aliceDb.collection("brokers").doc("broker_draft").get());
  await assertSucceeds(aliceDb.collection("brokers").where("published", "==", true).get());

  // Regular user can increment clickCount by +1 only on published broker
  await assertSucceeds(
    aliceDb.collection("brokers").doc("broker_pub").update({
      clickCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user cannot jump clickCount by +10 or alter affiliateUrl
  await assertFails(
    aliceDb.collection("brokers").doc("broker_pub").update({
      clickCount: 11,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("brokers").doc("broker_pub").update({
      affiliateUrl: "https://evil.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin creates prop firm with full pricing, rating, and trading rules
  await assertSucceeds(
    adminDb.collection("prop_firms").doc("firm_1").set({
      name: "Prime Funded",
      description: "Two-step evaluation",
      challengeTypes: "1-Step, 2-Step",
      challengePrice: "From $59 ($10K) - $999 ($200K)",
      rating: "4.9 / 5.0",
      profitTarget: "8% / 5%",
      maxDailyDrawdown: "5%",
      maxOverallDrawdown: "10%",
      profitSplit: "85%",
      accountSizes: "$10K - $200K",
      payoutFrequency: "Bi-weekly / On-demand",
      minTradingDays: "3 Days",
      maxAllocation: "$400K (Scale to $2M)",
      platforms: "MT4, MT5, cTrader",
      tradingRules: "News trading & EAs allowed",
      affiliateUrl: "https://example.com/?ref=prop",
      featured: true,
      published: true,
      clickCount: 0,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("brokers").doc("broker_pub").update({
      minDeposit: "$10",
      spreadsFrom: "0.0 pips",
      maxLeverage: "1:500",
      rating: "4.8 / 5.0",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("prop_firms").where("published", "==", true).get());
});

test("Articles (with market analysis tags), Calendar Events, Site Settings, and Affiliate Clicks", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("articles").doc("art_1").set({
      title: "XAU/USD Liquidity Sweep Setup",
      summary: "Technical outlook for Gold ahead of FOMC",
      body: "Detailed macro & price action context.",
      category: "ANALYSIS",
      sourceName: "Xsychofx Research",
      pairTag: "XAU/USD",
      marketBias: "BULLISH",
      published: true,
      featured: true,
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("articles").doc("art_bad_bias").set({
      title: "Invalid Bias",
      summary: "Test",
      body: "Body",
      category: "ANALYSIS",
      sourceName: "Xsychofx Research",
      marketBias: "UNKNOWN",
      published: true,
      featured: false,
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("articles").where("published", "==", true).get());
  await assertFails(aliceDb.collection("articles").get());

  await assertSucceeds(
    adminDb.collection("calendar_events").doc("ev_1").set({
      title: "US Non-Farm Payrolls",
      country: "United States",
      currency: "USD",
      impact: "HIGH",
      eventEpochMillis: Date.now() + 86400000,
      previousValue: "212K",
      forecastValue: "195K",
      actualValue: "",
      details: "Monthly US employment report",
      sourceName: "Admin Desk",
      published: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("calendar_events").where("published", "==", true).get());

  await assertSucceeds(
    adminDb.collection("site_settings").doc("main").set({
      siteName: "Xsychofx Markets",
      heroHeadline: "Institutional Forex Intelligence",
      heroSubtitle: "Markets, Charts, Macro & Verified Partners",
      showHeroSection: true,
      showMarketTicker: true,
      showNewsSection: true,
      showCalendarSection: true,
      showFeaturedPartners: true,
      calendarSourceMode: "HYBRID",
      newsSourceMode: "HYBRID",
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("site_settings").doc("main").get());
  await assertFails(
    aliceDb.collection("site_settings").doc("main").update({
      heroHeadline: "Hacked",
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Affiliate click tracking
  await assertSucceeds(
    aliceDb.collection("affiliate_clicks").doc("clk_1").set({
      partnerId: "broker_pub",
      partnerType: "BROKER",
      partnerName: "Apex Liquidity",
      referralUrl: "https://example.com/?ref=xsychofx",
      userId: ALICE_UID,
      createdAt: ts,
    })
  );
  await assertFails(aliceDb.collection("affiliate_clicks").get());
  await assertSucceeds(aliceDb.collection("affiliate_clicks").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("affiliate_clicks").get());
});
