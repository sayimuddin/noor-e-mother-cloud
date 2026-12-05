# Noor-e-Mother v0.8.10 — Pregnancy & Reminder Update

## এই সংস্করণে পরিবর্তন
- Baby Development অংশে ১–৪০ সপ্তাহের জন্য সপ্তাহভিত্তিক সাধারণ তথ্য যোগ করা হয়েছে। এগুলো শিক্ষামূলক; চিকিৎসা-পরামর্শ বা fetal growth measurement নয়।
- Medicine Reminder-এ আজকের pending medicine দেখানো এবং ব্যবহারকারীকে “ওষুধ খেয়েছি” দিয়ে dose acknowledge করার ব্যবস্থা যোগ করা হয়েছে।
- অ্যাপ চালু থাকা অবস্থায় নির্ধারিত সময়ের পর ৫ মিনিট অন্তর reminder পুনরায় দেখানো হবে, যতক্ষণ না dose taken হিসেবে চিহ্নিত হয়।
- ভবিষ্যতের LMP তারিখ দিলে gestational age ঋণাত্মক না দেখানোর guard যোগ করা হয়েছে।
- Service worker cache version bump করা হয়েছে যাতে নতুন app.js আপডেট হয়।

## সীমাবদ্ধতা ও নিরাপত্তা
- PWA/browser-এ ৫ মিনিটের পুনরাবৃত্তি অ্যাপ খোলা/চালু থাকা অবস্থায় নির্ভরযোগ্য। অ্যাপ বন্ধ, ফোন reboot, battery optimization বা browser suspension অবস্থায় guaranteed alarm নয়।
- Native Android exact alarm/notification implementation আলাদাভাবে build ও বাস্তব ফোনে পরীক্ষা করতে হবে।
- Baby development text সাধারণ তথ্য; ultrasound, growth chart বা ব্যক্তিগত চিকিৎসা মূল্যায়নের বিকল্প নয়।
- Cloud Sync, Google Login, Admin ও Noor AI চালু করতে Firebase ও backend deploy/configuration এখনো প্রয়োজন।
- Medical record module-এ এই সংস্করণে report metadata/note সংরক্ষণ হয়; original scan/photo file upload vault feature নয়।

## Validation
- app.js syntax: Node.js `node --check`
- Quran JSON bundle: 114 surah files retained from supplied source package.
- Browser, Firebase, Android native alarm, GPS, compass and real-device QA not performed in this build environment.
