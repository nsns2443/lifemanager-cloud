জীবন ব্যবস্থাপনা (LifeManager Cloud) — Cloudflare Web App + Dedicated Android APK
=================================================================================

মূল ফাইল (Cloudflare-এর জন্য মাত্র ২টি ফাইল!):
1. worker.js      — সম্পূর্ণ ব্যাকএন্ড API + পুরো ওয়েব অ্যাপ HTML এক ফাইলে (টেবিল অটো তৈরি হয়)
2. wrangler.toml  — D1 ডাটাবেস ও Cron ট্রিগার কনফিগ
   (schema.sql ঐচ্ছিক রেফারেন্স হিসেবে দেওয়া আছে)

Android APK-এর জন্য:
3. .github/workflows/build-apk.yml — GitHub Actions-এ অটো APK বিল্ড
4. LifeManagerApp/                 — ডেডিকেটেড APK প্রজেক্ট (প্যাকেজ: com.lifemanager.cloud, নীল আইকন)

দ্রুত সেটআপ:
১) Cloudflare Dashboard > Storage & Databases > D1 SQL Database > Create ("lifemanager-db")।
২) তৈরি হওয়া Database ID কপি করে wrangler.toml-এর REPLACE_WITH_YOUR_D1_DATABASE_ID জায়গায় বসান।
৩) এই পুরো ফোল্ডারের ফাইলগুলো নতুন একটি GitHub রিপোজিটরিতে (যেমন: lifemanager-cloud) আপলোড/কমিট করুন।
৪) Cloudflare Dashboard > Workers & Pages > Create > Import a repository > আপনার রিপো সিলেক্ট করে Deploy দিন।
৫) লাইভ লিংক (https://life-manager.xxx.workers.dev) ব্রাউজারে খুলুন > প্রথমবার রেজিস্টার করলেই আপনি মাস্টার ইউজার হয়ে যাবেন।
৬) (ঐচ্ছিক) লিংকটি LifeManagerApp/app/src/main/java/com/lifemanager/cloud/MainActivity.java এর DEFAULT_URL-এ বসিয়ে কমিট করলে APK খোলার সাথে সাথে সরাসরি ঢুকে যাবে। না বসালেও প্রথমবার APK লিংক চাইবে ও সেভ করে রাখবে।
৭) GitHub > Actions ট্যাব > Build LifeManager Cloud APK > Artifacts থেকে LifeManager-Cloud-APK ডাউনলোড করে ফোনে ইনস্টল করুন।

=================================================================================
v3 আপডেট (পুরোনো কোনো লজিক না বদলে):
- নতুন কাস্টম গ্র্যাডিয়েন্ট লোগো (ওয়েব ফ্যাভিকন, লগইন, সাইডবার ও Android ic_launcher.xml)
- নিচের ＋ (যোগ) কুইক-অ্যাড মেনুতে সরাসরি "বরাদ্দ পেলাম" (Fund_In) ও "বরাদ্দ খরচ" (Fund_Out) শর্টকাট
- মোবাইলে আরও কমপ্যাক্ট ভিউ
- জিরো-ব্লিঙ্ক মিলিসেকেন্ড আপডেট (রিফ্রেশ/আমল/টাস্ক/সেভে স্ক্রিন ঝিলিক দেবে না ও স্ক্রল হারাবে না)
- MainActivity.java-তে স্থায়ী Cloudflare লিংক ও wrangler.toml-এ workers_dev = true যুক্ত
