pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "ChiTieu"
include(":app")

// Chỉ dùng khi thử trên máy ảo: app giả đóng vai ngân hàng để gửi thông báo mẫu. Không nằm trong APK phát hành.
if (System.getenv("GOI_GIA") != null) {
    include(":gia-lap")
    project(":gia-lap").projectDir = file("kiem-thu/gia-lap")
}
