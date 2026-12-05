NOOR-E-MOTHER — TERMUX CLOUD APK BUILDER

গুরুত্বপূর্ণ:
- Termux-এ Windows BAT চলে না; TERMUX-START.sh চালাতে হবে।
- ফোনে Android SDK/Gradle compile হয় না; GitHub Actions cloud runner-এ APK build হবে।
- GitHub account ও internet connection দরকার।
- GitHub-এ একটি EMPTY repository আগে তৈরি করুন (README/license/gitignore যোগ করবেন না)।
- তারপর ZIP Extract করে Termux-এ সেই ফোল্ডারে যান এবং:
    chmod +x TERMUX-START.sh
    ./TERMUX-START.sh
- Script gh login করাবে; browser/device code দিয়ে অনুমতি দিন।
- এরপর খালি GitHub repo URL দিন।
- Push হলেই Actions workflow build শুরু করবে।
- GitHub > Repository > Actions > Noor-e-Mother Android APK > successful run > Artifacts থেকে APK নামান।
- Build failure হলে Actions run-এর Build debug APK log পাঠান।

সীমাবদ্ধতা:
- Source-এ থাকা native Android project-ই build হয়; এই workflow নিজে থেকে নতুন features তৈরি করে না।
- Firebase Android Google Sign-In চালাতে Firebase Console থেকে google-services.json Android app-এর
  app/google-services.json-এ নিরাপদে যোগ করতে হবে। এই ফাইল private রাখতে চাইলে GitHub Secrets workflow আলাদা করে সেটআপ করতে হবে।
- Debug APK Play Store release-signed নয়।
- Workflow-এ Actions marketplace-এ থাকা official actions ব্যবহার করা হয়েছে।
