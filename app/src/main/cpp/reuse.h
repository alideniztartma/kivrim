#pragma once
#include <cstddef>
#include <vector>

namespace kivrim {
// Keep one token to refresh the logits even on exact prompt matches.
template<typename Token>
std::size_t reusable(const std::vector<Token>& previous, const std::vector<Token>& next) {
    std::size_t i = 0;
    while (i < previous.size() && i + 1 < next.size() && previous[i] == next[i]) ++i;
    return i;
}

template<typename Token, class Trim, class Reset>
std::size_t align(std::vector<Token>& cache, const std::vector<Token>& next, Trim trim, Reset reset) {
    auto n = reusable(cache, next);
    if (!n || (n < cache.size() && !trim(n))) {
        reset();
        n = 0;
    }
    cache.resize(n);
    return n;
}
}
