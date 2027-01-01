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
option(KIVRIM_OPENCL "Optional Android Adreno backend" ${ANDROID})
if(ANDROID AND KIVRIM_OPENCL)
    FetchContent_Declare(cl_headers
        URL https://codeload.github.com/KhronosGroup/OpenCL-Headers/tar.gz/8a97ebc88daa3495d6f57ec10bb515224400186f
        SOURCE_SUBDIR headers_only)
    FetchContent_MakeAvailable(cl_headers)
    list(PREPEND CMAKE_MODULE_PATH "${CMAKE_CURRENT_SOURCE_DIR}/opencl")
    set(GGML_OPENCL ON CACHE BOOL "" FORCE)
    set(GGML_OPENCL_USE_ADRENO_BIN_KERNELS OFF CACHE BOOL "" FORCE)
    set(GGML_OPENCL_ADRENO_BIN_KERNELS_FETCH OFF CACHE BOOL "" FORCE)
    set(GGML_OPENCL_TARGET_VERSION 300 CACHE STRING "" FORCE)
else()
    set(GGML_OPENCL OFF CACHE BOOL "" FORCE)
endif()
option(KIVRIM_HEXAGON "Snapdragon HTP for Android" OFF)
set(GGML_HEXAGON ${KIVRIM_HEXAGON} CACHE BOOL "" FORCE)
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
    if(KIVRIM_HEXAGON)
        # Defer loading FastRPC until the user explicitly requests it.
        target_compile_options(ggml PRIVATE -UGGML_USE_HEXAGON)
        target_compile_definitions(kivrim PRIVATE KIVRIM_HEXAGON)
        target_link_libraries(kivrim PRIVATE ggml-hexagon ${CMAKE_DL_LIBS})
    endif()
    if(KIVRIM_OPENCL)
        # The CPU path must never probe a vendor driver. Register on explicit opt-in.
        target_compile_options(ggml PRIVATE -UGGML_USE_OPENCL)
        find_package(Python3 REQUIRED COMPONENTS Interpreter)
        set(DISPATCH "${CMAKE_CURRENT_BINARY_DIR}/kivrim_cl.h")
        set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS opencl/dispatch.py)
        execute_process(COMMAND "${Python3_EXECUTABLE}" "${CMAKE_CURRENT_SOURCE_DIR}/opencl/dispatch.py"
            "${cl_headers_SOURCE_DIR}/CL/cl.h" "${llama_src_SOURCE_DIR}/ggml/src/ggml-opencl"
            "${DISPATCH}" COMMAND_ERROR_IS_FATAL ANY)
        target_compile_options(ggml-opencl PRIVATE "-include${DISPATCH}")
        target_compile_definitions(ggml-opencl PRIVATE GGML_OPENCL_STATIC)
        target_sources(kivrim PRIVATE opencl/device.cpp)
        target_compile_definitions(kivrim PRIVATE KIVRIM_OPENCL GGML_OPENCL_TARGET_VERSION=300)
        target_include_directories(kivrim PRIVATE "${CMAKE_CURRENT_BINARY_DIR}" "${cl_headers_SOURCE_DIR}")
        target_link_libraries(kivrim PRIVATE ggml-opencl ${CMAKE_DL_LIBS})
    endif()
else()
    # Linux JVM integration test only. The production APK still targets arm64-v8a.
    find_package(JNI REQUIRED)
    target_include_directories(kivrim PRIVATE ${JNI_INCLUDE_DIRS})
endif()
