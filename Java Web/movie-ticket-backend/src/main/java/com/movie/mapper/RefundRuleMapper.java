package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.RefundRule;
import com.movie.vo.RefundRuleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 退票规则配置 Mapper
 */
@Mapper
public interface RefundRuleMapper extends BaseMapper<RefundRule> {

    /** 按范围具体度、优先级、创建顺序返回全部未删除规则 */
    List<RefundRuleVO> selectOrderedRules(@Param("scopeType") Integer scopeType,
                                          @Param("status") Integer status);

    RefundRuleVO selectRuleVOById(@Param("id") Long id);
}
