package com.cssd.flow;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

final class MpTableInfo {
    private MpTableInfo() {
    }

    static void init(Class<?>... types) {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        for (Class<?> type : types) {
            TableInfoHelper.initTableInfo(assistant, type);
        }
    }
}
