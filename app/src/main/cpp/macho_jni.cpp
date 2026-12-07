#include <jni.h>
#include <cstdint>
#include <cstdio>
#include <mutex>
#include <string>
#include <vector>

#if MACHO_WITH_CACTUS
#include "cactus.h"
#endif

namespace {
std::mutex gEngineMutex;
bool gModelLoaded = false;
std::string gLoadedPath;
constexpr int kOutputCapacity = 16 * 1024 * 1024;

std::string fromJString(JNIEnv* env, jstring value) {
    if (value == nullptr) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

jstring toJString(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

std::string nativeError(const char* prefix) {
#if MACHO_WITH_CACTUS
    const char* detail = cactus_last_error();
    return std::string(prefix) + (detail ? detail : "Unknown Cactus runtime error.");
#else
    return std::string(prefix) + "Cactus runtime is not linked.";
#endif
}
}  // namespace

extern "C" JNIEXPORT jboolean JNICALL
Java_ke_wulfzzbyte_machoplus_core_vision_NativeMirage_nativeRuntimeAvailable(JNIEnv*, jobject) {
#if MACHO_WITH_CACTUS
    return JNI_TRUE;
#else
    return JNI_FALSE;
#endif
}

extern "C" JNIEXPORT jstring JNICALL
Java_ke_wulfzzbyte_machoplus_core_vision_NativeMirage_nativeLoadModel(
    JNIEnv* env, jobject, jstring modelPath) {
#if MACHO_WITH_CACTUS
    std::lock_guard<std::mutex> lock(gEngineMutex);
    const std::string path = fromJString(env, modelPath);
    if (gModelLoaded && gLoadedPath == path) return toJString(env, "OK");

    FILE* file = std::fopen(path.c_str(), "rb");
    if (!file) return toJString(env, "Could not open model file.");
    if (std::fseek(file, 0, SEEK_END) != 0) {
        std::fclose(file);
        return toJString(env, "Could not seek model file.");
    }
    const long size = std::ftell(file);
    if (size <= 0 || std::fseek(file, 0, SEEK_SET) != 0) {
        std::fclose(file);
        return toJString(env, "Model file is empty or unreadable.");
    }

    std::vector<unsigned char> bytes(static_cast<size_t>(size));
    const size_t count = std::fread(bytes.data(), 1, bytes.size(), file);
    std::fclose(file);
    if (count != bytes.size()) return toJString(env, "Could not read complete model file.");

    const int code = cactus_load(bytes.data(), static_cast<unsigned long long>(bytes.size()));
    if (code < 0) {
        gModelLoaded = false;
        gLoadedPath.clear();
        return toJString(env, nativeError("cactus_load failed: "));
    }
    if ((cactus_models() & CACTUS_VISION) == 0) {
        gModelLoaded = false;
        gLoadedPath.clear();
        return toJString(env, "Loaded archive does not expose the Mirage vision capability.");
    }
    gModelLoaded = true;
    gLoadedPath = path;
    return toJString(env, "OK");
#else
    (void)modelPath;
    return toJString(env, "RUNTIME_NOT_LINKED: build with the pinned Cactus Android ARM64 runtime.");
#endif
}

extern "C" JNIEXPORT jstring JNICALL
Java_ke_wulfzzbyte_machoplus_core_vision_NativeMirage_nativeDescribeRgb(
    JNIEnv* env, jobject, jbyteArray rgbArray, jint width, jint height,
    jstring optionsJson, jstring language, jstring keywords) {
#if MACHO_WITH_CACTUS
    std::lock_guard<std::mutex> lock(gEngineMutex);

    if (!gModelLoaded) {
        return toJString(env, "{\"success\":false,\"error\":\"Mirage model is not loaded.\"}");
    }
    if (rgbArray == nullptr || width <= 0 || height <= 0) {
        return toJString(env, "{\"success\":false,\"error\":\"Invalid RGB image parameters.\"}");
    }

    const jsize length = env->GetArrayLength(rgbArray);
    const int64_t required = static_cast<int64_t>(width) * static_cast<int64_t>(height) * 3;
    if (required <= 0 || required != length) {
        return toJString(env, "{\"success\":false,\"error\":\"RGB24 byte length mismatch.\"}");
    }

    jbyte* pixels = env->GetByteArrayElements(rgbArray, nullptr);
    if (pixels == nullptr) {
        return toJString(env, "{\"success\":false,\"error\":\"Could not access RGB image bytes.\"}");
    }
    const std::string options = fromJString(env, optionsJson);
    const std::string lang = fromJString(env, language);
    const std::string keywordText = fromJString(env, keywords);
    std::vector<char> output(static_cast<size_t>(kOutputCapacity), '\0');

    // cactus_describe returns a status code; JSON is null-terminated in the output buffer.
    const int code = cactus_describe(
        reinterpret_cast<const unsigned char*>(pixels),
        width,
        height,
        options.empty() ? nullptr : options.c_str(),
        lang.empty() ? "en" : lang.c_str(),
        keywordText.empty() ? nullptr : keywordText.c_str(),
        output.data(),
        static_cast<int>(output.size())
    );

    env->ReleaseByteArrayElements(rgbArray, pixels, JNI_ABORT);
    if (code < 0) return toJString(env, nativeError("cactus_describe failed: "));
    if (output[0] == '\0') {
        return toJString(env, "{\"success\":false,\"error\":\"Mirage returned an empty result.\"}");
    }
    return toJString(env, std::string(output.data()));
#else
    (void)rgbArray;
    (void)width;
    (void)height;
    (void)optionsJson;
    (void)language;
    (void)keywords;
    return toJString(env, "{\"success\":false,\"error\":\"RUNTIME_NOT_LINKED: connect Cactus first.\"}");
#endif
}
