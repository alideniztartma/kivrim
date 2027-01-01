# Android provides no NDK link library for OpenCL. Use the Khronos headers
# for types and load only the app-visible vendor implementation on request.
set(OpenCL_INCLUDE_DIRS "${cl_headers_SOURCE_DIR}")
set(OpenCL_LIBRARIES "${CMAKE_DL_LIBS}")
set(OpenCL_FOUND TRUE)
