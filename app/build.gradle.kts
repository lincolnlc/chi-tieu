plugins {
    id("com.android.application")
}

// Trên GitHub, số bản tăng theo mỗi lần build để bản mới cài đè được bản cũ. Build tại máy thì là bản 1.
val soBan = System.getenv("SO_BAN")?.toIntOrNull() ?: 1
val tepKhoa: String? = System.getenv("TEP_KHOA")

android {
    namespace = "com.lincoln.chitieu"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lincoln.chitieu"
        minSdk = 34
        targetSdk = 36
        versionCode = soBan
        versionName = "1.0.$soBan"
    }

    // Khóa ký chỉ lấy từ GitHub Secrets, không bao giờ nằm trong mã nguồn.
    signingConfigs {
        if (tepKhoa != null) {
            create("chinhThuc") {
                storeFile = file(tepKhoa)
                storePassword = System.getenv("MAT_KHAU_KHOA")
                keyAlias = "chitieu"
                keyPassword = System.getenv("MAT_KHAU_KHOA")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("chinhThuc")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
