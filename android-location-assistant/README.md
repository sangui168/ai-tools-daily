# 全球定位助手（Android）

个人使用的 Android 模拟定位辅助工具。城市数据库已内置在 APK 中，可离线搜索和选择，不需要手动输入经纬度。

## 全球城市数据库
- 收录 **24,104 个城市/聚居地**，覆盖 **244 个国家和地区**。
- 以中文显示国家名称，同时支持用英文国家名、城市名和地区名搜索。
- 城市记录含经纬度，选择后可直接设为 Android 模拟位置。
- 数据范围：GeoNames 的 cities15000 数据集，即人口超过 15,000 的城市及较小规模的首都/政府所在地；不是全球每一个村庄或小型聚居点。
- 数据来源：GeoNames（CC BY 4.0），经整理并加入中文国家名称。GeoNames 数据按“原样”提供，不保证完全准确或实时。

## 构建
使用 JDK 17、Gradle 8.9、Android Gradle Plugin 8.7.3、compileSdk 35。执行 `gradle assembleDebug`。
APK 输出：`app/build/outputs/apk/debug/app-debug.apk`。

## 手机设置
1. 安装 APK。
2. 在系统设置中启用“开发者选项”。
3. 打开“选择模拟位置信息应用”（不同品牌名称可能不同），选择“全球定位助手”。
4. 返回应用，搜索国家或城市并选择，点击“设置为模拟位置”。
5. 点击“打开微信”测试。停止模拟定位可在系统设置中切换回“无”，或强制停止本应用。

模拟定位仅改变 Android 提供给应用的位置来源；微信可能忽略或检测模拟定位，也可能限制“附近的人”功能，本工具不能绕过微信校验或风控，无法保证微信一定显示目标城市的用户。

## 数据许可
GeoNames 数据采用 Creative Commons Attribution 4.0 International（CC BY 4.0）：https://creativecommons.org/licenses/by/4.0/ 。来源：https://www.geonames.org/ 。
