#pragma once

#include <llama.h>
#include <jinja/parser.h>
#include <algorithm>
#include <memory>
#include <string>
#include <vector>

namespace kivrim {
inline std::string gemma4(const llama_chat_message *chat, int count, bool think, const std::string &system) {
    std::string out;
    if (think || !system.empty()) {
        out="<|turn>system\n";
        if (think) out+="<|think|>\n";
        out+=system+"<turn|>\n";
    }
    for (int i=0; i<count; ++i) {
        out += i%2 == 0 ? "<|turn>user\n" : "<|turn>model\n";
        out += chat[i].content;
        out += "<turn|>\n";
    }
    out += "<|turn>model\n";
    if (think) out += "<|channel>thought\n";
    return out;
}

inline bool endsWith(const std::string &s, const std::string &tail) {
    const auto end = s.find_last_not_of(" \t\r\n");
    return end != std::string::npos && end + 1 >= tail.size()
        && s.compare(end + 1 - tail.size(),tail.size(),tail) == 0;
}

// Compiled once per open model. Each request has a fresh scope. No tools or file access.
class ChatFormat {
    std::string source, fallback, bos, eos;
    std::unique_ptr<jinja::program> program;

    std::string render(const llama_chat_message *chat, int count, int thinking, const std::string &system) const {
        using namespace jinja;
        context ctx(source);
        auto messages = mk_val<value_array>();
        if (!system.empty()) {
            auto instruction=mk_val<value_object>();
            instruction->insert("role",mk_val<value_string>(std::string("system")));
            instruction->insert("content",mk_val<value_string>(system));
            messages->push_back(instruction);
        }
        for (int i=0; i<count; ++i) {
            auto msg = mk_val<value_object>();
            msg->insert("role",mk_val<value_string>(std::string(chat[i].role)));
            msg->insert("content",mk_val<value_string>(std::string(chat[i].content)));
            messages->push_back(msg);
        }
        ctx.set_val("messages",messages);
        ctx.set_val("add_generation_prompt",mk_val<value_bool>(true));
        ctx.set_val("bos_token",mk_val<value_string>(bos));
        ctx.set_val("eos_token",mk_val<value_string>(eos));
        if (thinking != 0) ctx.set_val("enable_thinking",mk_val<value_bool>(thinking > 0));
        if (thinking>0 && source.find("reasoning_effort")!=std::string::npos) {
            const std::string effort=thinking==1 ? "low" : thinking==2 ? "medium" : "high";
            ctx.set_val("reasoning_effort",mk_val<value_string>(effort));
        }
        runtime exec(ctx);
        return runtime::gather_string_parts(exec.execute(*program))->as_string().str();
    }

    static std::string builtIn(const std::string &name, const llama_chat_message *chat, int count) {
        if (name.empty()) return {};
        std::vector<char> buf(8192);
        auto apply = [&] {
            return llama_chat_apply_template(name.c_str(),chat,count,true,buf.data(),buf.size());
        };
        int n = apply();
        if (n >= int(buf.size()) && n < 1024*1024) { buf.resize(n+1); n=apply(); }
        if (n<=0 || n>=int(buf.size())) return {};
        return {buf.data(),static_cast<size_t>(n)};
    }

public:
    std::string used;
    void init(const llama_model *model) {
        const auto *vocab = llama_model_get_vocab(model);
        const auto *tmpl = llama_model_chat_template(model,nullptr);
        if (tmpl && std::char_traits<char>::length(tmpl) <= 128*1024) source = tmpl;
        auto special = [&](llama_token token) -> std::string {
            if (token == LLAMA_TOKEN_NULL) return {};
            char buf[512];
            int n = llama_token_to_piece(vocab,token,buf,sizeof(buf),0,true);
            return n > 0 ? std::string(buf,n) : "";
        };
        bos = special(llama_vocab_bos(vocab));
        eos = special(llama_vocab_eos(vocab));
        char arch[128]{};
        llama_model_meta_val_str(model,"general.architecture",arch,sizeof(arch));
        auto has = [&](const std::string &marker) {
            if (source.find(marker) != std::string::npos) return true;
            llama_token token;
            return llama_tokenize(vocab,marker.data(),marker.size(),&token,1,false,true)==1 &&
                special(token)==marker;
        };
        const std::string family(arch);
        if (family=="gemma4" || has("<|turn>")) fallback="gemma4";
        else if (has("<|im_start|>")) fallback="chatml";
        else if (has("<|start_header_id|>")) fallback="llama3";
        else if (has("<start_of_turn>") || family.find("gemma")==0) fallback="gemma";
        else if (has("<｜User｜>")) fallback="deepseek3";
        else if (has("<|assistant|>") && has("<|end|>")) fallback="phi3";
        else if (has("[INST]")) fallback="mistral-v3";
        else if (family.find("qwen")==0) fallback="chatml";
        if (source.find("messages")!=std::string::npos) {
            try {
                jinja::lexer lexer;
                auto tokens=lexer.tokenize(source);
                program=std::make_unique<jinja::program>(jinja::parse_from_tokens(tokens));
            } catch (const std::exception &) { program.reset(); }
        }
    }

    bool gemmaChannel=false;

    // Preserve system instructions when old turns are trimmed. If the template
    // rejects system roles, retry with the instruction in the oldest retained user turn.
    std::string format(const llama_chat_message *chat, int count, int thinking, const std::string &choice,
                       const std::string &system) {
        std::vector<llama_chat_message> merged(chat,chat+count);
        std::string first;
        if (!system.empty()) {
            first=system+"\n\n"+chat[0].content;
            merged[0].content=first.c_str();
        }
        gemmaChannel=false;
        std::string out;
        const auto &preset = choice.empty() ? fallback : choice;
        if (choice.empty() && program) {
            for (int pass=0; pass<(system.empty()?1:2); ++pass) {
                try {
                    auto result=pass==0 ? render(chat,count,thinking,system) : render(merged.data(),count,thinking,"");
                    if (result.size()>1024*1024 || result.find(chat[count-1].content)==std::string::npos ||
                        (!system.empty() && result.find(system)==std::string::npos)) continue;
                    if (preset=="gemma4" && thinking>0 && endsWith(result,"<|turn>model"))
                        result+="<|channel>thought\n";
                    gemmaChannel=endsWith(result,"<|channel>thought");
                    used="jinja";
                    return result;
                } catch (const std::exception &) { /* try a user-only template */ }
            }
        }
        if (preset=="gemma4") {
            used=preset;
            gemmaChannel=thinking>0;
            return gemma4(chat,count,thinking>0,system);
        }
        // Prefer a separate system role when supported by a built-in formatter.
        std::vector<llama_chat_message> roles(chat,chat+count);
        if (!system.empty()) roles.insert(roles.begin(),llama_chat_message{"system",system.c_str()});
        auto apply=[&](const std::string &name) {
            auto prompt=builtIn(name,roles.data(),int(roles.size()));
            if (!system.empty() && prompt.find(system)==std::string::npos)
                prompt=builtIn(name,merged.data(),count);
            return prompt;
        };
        if (choice.empty() && !source.empty()) {
            out=apply(source);
            if (!out.empty()) { used="builtin"; return out; }
        }
        if (!preset.empty() && preset!="plain") {
            out=apply(preset);
            if (!out.empty()) { used=preset; return out; }
        }
        used="plain";
        if (!system.empty()) out="System: "+system+"\n";
        for(int i=0; i<count; ++i) {
            out += i%2 ? "Assistant: " : "User: ";
            out += chat[i].content;
            out += '\n';
        }
        return out+"Assistant:";
    }
    bool useModeDirective(const std::string &choice) const {
        return choice=="chatml" || (choice.empty() && fallback=="chatml" &&
            (!program || source.find("enable_thinking")==std::string::npos));
    }
};
} // namespace kivrim
