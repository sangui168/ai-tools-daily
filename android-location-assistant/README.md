# 全球定位助手（Android）

个人使用的 Android 模拟定位辅助工具。它通过 Android 测试定位提供器设置设备位置；不读取微信数据、不访问微信账号，也不保证微信“附近的人”会接受或展示模拟位置。

## 构建
使用 Android Studio / Gradle，JDK 17，Android Gradle Plugin 8.7.3，compileSdk 35。执行 gradle assembleDebug。APK 输出在 app/build/outputs/apk/debug/app-debug.apk。

## 手机设置
1. 安装 APK。
2. 在系统设置中启用开发者选项。
3. 打开“选择模拟位置信息应用”（不同品牌名称可能不同），选择“全球定位助手”。
4. 返回应用，搜索并选择城市，点击“设置为模拟位置”。
5. 点击“打开微信”测试。停止模拟定位可在系统设置中切换回“无”，或强制停止本应用。

如果系统或微信检测并拒绝模拟定位，本应用不能绕过其校验或风控。不同 Android / 厂商系统的行为可能不同。
