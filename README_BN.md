# VIBRA Android (Kotlin + Jetpack Compose + Supabase)

এটি VIBRA-র প্রথম Android Studio source project / working MVP foundation। এতে Supabase Auth (email/password), `videos` Storage bucket-এ authenticated upload, `videos` table-এ metadata insert, published video feed এবং video playback যুক্ত আছে। Record বোতাম Android-এর ফোনে থাকা camera app খুলে MP4 রেকর্ড করে; তারপর VIBRA-তে Publish করা যায়।

## দরকার হবে
- Android Studio (একটি সাম্প্রতিক stable version)
- JDK 17
- Android SDK Platform 35
- আপনার Supabase project (এই project-এ URL ও publishable key বসানো আছে)

## চালানোর ধাপ
1. ZIP extract করুন।
2. Android Studio → Open → `VIBRA-Android` folder নির্বাচন করুন।
3. Gradle Sync শেষ হতে দিন। প্রথমবার internet লাগবে, কারণ Gradle dependencies download হবে।
4. ফোনে Developer options → USB debugging চালু করে Run চাপুন, অথবা Build → Build APK(s)।

## Supabase-এ যাচাই
- Auth → Providers-এ Email provider enabled থাকতে হবে।
- Email confirmation চালু থাকলে Sign up-এর পরে ইমেইল confirm করে Sign in করুন।
- `videos` bucket-এর নাম ঠিক `videos` হতে হবে।
- `videos` table-এ `user_id`, `title`, `description`, `video_url`, `video_type`, `duration_seconds`, `status` columns থাকতে হবে।
- Storage upload policy-তে object path-এর প্রথম folder অবশ্যই signed-in user's UUID হতে হবে: `<auth-user-uuid>/<filename>.mp4`। এই project সেই path-ই ব্যবহার করে।
- ভিডিও select policy যেন published rows পড়তে দেয়।

## সীমাবদ্ধতা—গুরুত্বপূর্ণ
এটি একটি কার্যকর প্রথম MVP, TikTok-এর পূর্ণ production clone নয়। এই সংস্করণে camera capture (ফোনের camera app), gallery video selection, Supabase upload, email auth, video feed এবং playback আছে।

এখনও আলাদা করে implement/সংযুক্ত করতে হবে: in-app CameraX recording UI, built-in timeline editor/filters, licensed trending-music catalogue and audio mixing, likes/comments/follows UI + transactional policies, push notifications, moderation/admin dashboard, AdMob, creator payouts, analytics, deep links, robust resumable uploads, and production-grade session storage/error handling. Trending/commercial music ব্যবহার করতে rights-holder বা licensed provider-এর অনুমতি লাগবে।

## Upload size
বর্তমান bucket screenshot-এ 50 MB limit দেখা গেছে। কোডে safety check হিসেবে 50 MB-এর বেশি ফাইল reject করা হয়। বড় full-length video চালু করতে Supabase plan/bucket limit বাড়ানো, resumable/TUS upload, compression/transcoding এবং playback CDN strategy লাগবে।

## Security
- App-এ কেবল Supabase publishable key আছে; এটি client-side ব্যবহারের জন্য। কখনও `service_role` বা `sb_secret_` key Android app-এ রাখবেন না।
- RLS policies production launch-এর আগে security review করতে হবে।
- বর্তমান session SharedPreferences-এ রাখা হয়েছে MVP সহজ করার জন্য; production release-এর আগে Android Keystore-backed secure storage ব্যবহার করুন।
- Public bucket-এর public URL যে কেউ দেখতে পারবে। ব্যক্তিগত ভিডিওর জন্য private bucket + signed URLs ব্যবহার করুন।

## Build release
Android Studio → Build → Generate Signed Bundle / APK → Android App Bundle (AAB) নির্বাচন করুন। নিজের keystore নিরাপদে সংরক্ষণ করুন। Play Console-এর বর্তমান target API, Data safety, privacy policy, content rating, permissions, copyright এবং testing requirements পূরণ করতে হবে।

## মোবাইল থেকে APK build
কম্পিউটার না থাকলে `BUILD_FROM_MOBILE_BN.md` অনুসরণ করুন। এতে GitHub Actions cloud runner দিয়ে debug APK build ও download করার ধাপ আছে। এটি Play Store signed release নয়।

## Admin Panel (লোগোতে ৭ বার চাপ)

এই সংস্করণে VIBRA লোগোতে পরপর ৭ বার চাপলে অ্যাপ Supabase-এ বর্তমান সাইন-ইন করা অ্যাকাউন্টের Admin অনুমতি যাচাই করে। অনুমতি থাকলে Admin Panel খুলবে; সেখানে সাম্প্রতিক ভিডিও দেখা, রিফ্রেশ এবং ভিডিও/স্টোরেজ অবজেক্ট মুছে ফেলা যাবে। শুধু সাতবার চাপা নিরাপত্তা নয়—Supabase-এর `app_admins` টেবিল ও RLS নীতিই আসল অনুমতি নিয়ন্ত্রণ করে।

এই ZIP-এর `SUPABASE_ADMIN_SETUP_BN.sql` ফাইলে আপনার Supabase Auth UID `163e0ea7-6518-48f1-907f-04ed76a6051e` বসানো আছে। Supabase SQL Editor-এ ফাইলের সম্পূর্ণ SQL পেস্ট করে Run করুন। ফলাফলে ওই UID-সহ একটি row এলে অ্যাডমিন অনুমতি যুক্ত হয়েছে। মনে রাখবেন, এই Android অ্যাপ `profiles.role` নয়, `public.app_admins` টেবিল দেখে Admin অনুমতি যাচাই করে। এরপর অ্যাপে ওই একই Auth অ্যাকাউন্ট দিয়ে Sign out/Sign in করে লোগোতে পরপর ৭ বার চাপুন।

কখনো `service_role` বা `sb_secret_` key Android অ্যাপে রাখবেন না।

## AdMob

এই প্রজেক্টে AdMob App ID ও Ad Unit ID বসানোর জন্য এখনো কোনো বাস্তব বিজ্ঞাপন চালু করা হয়নি। AdMob অ্যাকাউন্ট ও অনুমোদন পাওয়ার পরে App ID, Banner/Interstitial/Rewarded Ad Unit ID এবং Google Mobile Ads SDK যুক্ত করে নতুন build করতে হবে। শুধু ID বসালেই SDK/বিজ্ঞাপন কোড ছাড়া বিজ্ঞাপন চলবে না।
