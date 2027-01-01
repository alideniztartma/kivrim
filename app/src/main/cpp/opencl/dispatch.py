"""Generate typed OpenCL dispatch for the API calls used by the pinned ggml backend."""
import pathlib
import re
import sys


def render(header, sources):
    declared = set(re.findall(r"CL_API_CALL\s+(cl[A-Z]\w+)\s*\(", header))
    used = set()
    for source in sources:
        code = re.sub(r"/\*.*?\*/|//[^\n]*", "", source, flags=re.S)
        used.update(re.findall(r"\bcl[A-Z]\w*\b", code))
    names = sorted(declared & used)
    if not {"clGetPlatformIDs", "clGetDeviceIDs", "clGetDeviceInfo"} <= set(names):
        raise ValueError("No OpenCL device API in source set")
    lines = [
        "#pragma once",
        "#define CL_TARGET_OPENCL_VERSION GGML_OPENCL_TARGET_VERSION",
        "#define CL_USE_DEPRECATED_OPENCL_1_2_APIS",
        "#include <CL/cl.h>",
        "#include <dlfcn.h>",
        "namespace kivrim_cl {",
    ]
    for name in names:
        lines.append(f"inline decltype(&::{name}) p_{name} = nullptr;")
    lines.append("inline bool bind(void *library) {")
    for name in names:
        lines.append(f'    p_{name} = reinterpret_cast<decltype(p_{name})>(dlsym(library, "{name}"));')
        lines.append(f"    if (!p_{name}) return false;")
    lines += ["    return true;", "}", "}"]
    for name in names:
        lines.append(f"#define {name} (*kivrim_cl::p_{name})")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    header, src, dst = map(pathlib.Path, sys.argv[1:])
    files = sorted(p for p in src.rglob("*") if p.suffix in {".cpp", ".h"})
    output = render(header.read_text(), (p.read_text() for p in files))
    if not dst.exists() or dst.read_text() != output:
        dst.write_text(output)
