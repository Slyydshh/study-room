package com.ik.exam.service;

import com.ik.exam.entity.Paper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ik.exam.vo.AiPaperVo;
import com.ik.exam.vo.PaperVo;

/**
 * 试卷服务接口
 */
public interface PaperService extends IService<Paper> {


    /**
     * 手动创建试卷
     * @param paperVo
     * @return
     */
    Paper creatPaper(PaperVo paperVo);

    /**
     * 修改试卷
     * @param id
     * @param paperVo
     * @return
     */
    Paper updatePaper(Integer id, PaperVo paperVo);

    /**
     * 删除试卷
     */
    void removePaper(Integer id);

    /**
     * 获取试卷详情
     * @param id
     * @return
     */
    Paper getPaperInfo(Integer id);

    /**
     * 智能组卷,根据规则生成试卷
     * @param aiPaperVo
     * @return
     */
    Paper createPaperWithAI(AiPaperVo aiPaperVo);
}