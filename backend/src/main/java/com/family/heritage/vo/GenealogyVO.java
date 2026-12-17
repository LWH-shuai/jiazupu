package com.family.heritage.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 族谱全树数据出参（Web G6 与后期小程序列表模式共用同一结构）
 */
@Data
@Builder
public class GenealogyVO {

    private List<PersonVO> persons;

    private List<MarriageVO> marriages;
}
