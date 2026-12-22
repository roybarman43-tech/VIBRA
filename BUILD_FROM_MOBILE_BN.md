# মোবাইল থেকে VIBRA APK তৈরি (কম্পিউটার ছাড়া)

## আগে Admin UID যুক্ত করুন
এই ZIP-এ আপনার Supabase Auth UID আগে থেকেই বসানো আছে: `163e0ea7-6518-48f1-907f-04ed76a6051e`। Supabase Dashboard → SQL Editor → New Query খুলে ZIP-এর `SUPABASE_ADMIN_SETUP_BN.sql` ফাইলের সম্পূর্ণ কোড পেস্ট করে Run করুন। ফলাফলে আপনার UID দেখা গেলে Admin row তৈরি হয়েছে। আগের `profiles.role` সেটিং আলাদা; এই Android অ্যাপ `public.app_admins` টেবিল ব্যবহার করে।

এই প্রজেক্টে GitHub Actions workflow যোগ করা আছে। GitHub-এর cloud runner-এ Android debug APK build করা যাবে। আপনার ফোনে Android Studio লাগবে না। তবে GitHub account ও ইন্টারনেট লাগবে।

## ১) ZIP Extract
- ফোনে ZIP ফাইল ডাউনলোড করুন।
- Files / ZArchiver দিয়ে `VIBRA-Android-Source.zip` Extract করুন।
- Extract হওয়া `VIBRA-Android` ফোল্ডারটি রাখুন।

## ২) GitHub-এ Source আপলোড
- Chrome-এ https://github.com/new খুলে নতুন repository বানান, যেমন `vibra-android`। Private রাখাই ভালো।
- Repository তৈরি হলে `Add file` → `Upload files` ব্যবহার করুন।
- Extract করা `VIBRA-Android` ফোল্ডারের **ভেতরের সব ফাইল ও ফোল্ডার** আপলোড করুন; বাইরের `VIBRA-Android` ফোল্ডারটি nested করে দেবেন না।
- `.github/workflows/android-build.yml` ফাইলটি অবশ্যই আপলোড হয়েছে কি না নিশ্চিত করুন।
- Commit changes করুন এবং branch-এর নাম `main` রাখুন।

> মোবাইল ব্রাউজারে একসঙ্গে অনেক ফাইল/ফোল্ডার আপলোড কঠিন হলে GitHub-এর ওয়েব UI-তে Desktop site চালু করুন। বিকল্প হিসেবে Termux + git ব্যবহার করা যায়, তবে সেটি একটু উন্নত পদ্ধতি।

## ৩) Cloud Build চালান
- Repository → Actions খুলুন।
- `Build VIBRA Android APK` workflow নির্বাচন করুন।
- `Run workflow` চাপুন (অথবা main-এ commit করলে স্বয়ংক্রিয়ভাবে শুরু হবে)।
- সবুজ Success হলে workflow run খুলুন।
- নিচে Artifacts থেকে `VIBRA-debug-APK` ডাউনলোড করুন। ZIP extract করে `app-debug.apk` ফোনে install করুন।

## গুরুত্বপূর্ণ সীমাবদ্ধতা
- এটি **debug/test APK**। Play Store-এ সরাসরি প্রকাশের জন্য signed release AAB, Play App Signing, privacy policy, Data safety, content rating, target API এবং Google Play review লাগবে।
- এই workflow Play Store-ready signed AAB বানায় না। Signing key তৈরি ও নিরাপদে সংরক্ষণ না করে release signing করা উচিত নয়।
- প্রথম build-এ dependency download হওয়ায় সময় ও ডেটা লাগবে।
- GitHub Actions-এর free quota/usage limit অ্যাকাউন্ট ও repository settings অনুযায়ী হতে পারে।
- Supabase URL ও publishable key client app-এ রাখা যায়; `sb_secret_` বা `service_role` key কখনো source code বা GitHub-এ দেবেন না।

## বর্তমান অ্যাপের বাস্তব অবস্থা
এই সোর্সটি প্রথম MVP foundation: email/password sign-up/sign-in, Supabase Storage-এ ভিডিও upload, ভিডিও metadata insert, short/full feed filter, Android camera app দিয়ে record এবং video playback।

এখনও পূর্ণাঙ্গভাবে তৈরি নয়: in-app camera controls, timeline video editor, audio mixing, licensed trending music catalogue, likes/comments/follows UI, push notifications, admin/moderation dashboard, AdMob monetization, creator payouts, resumable large-file upload ও production security hardening। এগুলো আলাদা development ও testing ধাপ।

## Supabase bucket limit
আপনার screenshot-এ `videos` bucket-এর file size limit 50 MB দেখা গেছে। বর্তমান upload code-ও 50 MB-এর বেশি reject করে। Full-length ভিডিওর জন্য Supabase plan/bucket limit, compression এবং resumable/TUS upload ব্যবস্থা আগে ঠিক করতে হবে।
