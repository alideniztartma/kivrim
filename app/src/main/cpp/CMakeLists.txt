cmake_minimum_required(VERSION 3.22)
project(kivrim LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
include(FetchContent)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
foreach(flag GGML_NATIVE GGML_OPENMP GGML_LLAMAFILE GGML_BACKEND_DL LLAMA_BUILD_COMMON LLAMA_BUILD_TOOLS LLAMA_BUILD_TESTS LLAMA_BUILD_EXAMPLES LLAMA_BUILD_SERVER LLAMA_BUILD_APP)
    set(${flag} OFF CACHE BOOL "" FORCE)
endforeach()
# Override FETCHCONTENT_SOURCE_DIR_LLAMA_SRC to build from a local checkout.
FetchContent_Declare(llama_src
    URL https://codeload.github.com/ggml-org/llama.cpp/tar.gz/7d9b57b782f3a37bbbae382aa725c459ff0b5705)
FetchContent_MakeAvailable(llama_src)
add_library(kivrim SHARED bridge.cpp)
# Only include the pinned text template interpreter, without the server or tools.
set(COMMON ${llama_src_SOURCE_DIR}/common)
target_sources(kivrim PRIVATE
    ${COMMON}/json.cpp ${COMMON}/unicode.cpp
    ${COMMON}/jinja/lexer.cpp ${COMMON}/jinja/parser.cpp
    ${COMMON}/jinja/runtime.cpp ${COMMON}/jinja/string.cpp ${COMMON}/jinja/value.cpp)
target_include_directories(kivrim PRIVATE ${COMMON})
target_link_libraries(kivrim PRIVATE llama vendor::nlohmann)
if(ANDROID)
    target_link_libraries(kivrim PRIVATE android log)
else()
    # Linux JVM integration test only. The production APK still targets arm64-v8a.
    find_package(JNI REQUIRED)
    target_include_directories(kivrim PRIVATE ${JNI_INCLUDE_DIRS})
endif()
