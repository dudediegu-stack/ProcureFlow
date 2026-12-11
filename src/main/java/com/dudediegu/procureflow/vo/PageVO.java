package com.dudediegu.procureflow.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

@Data
public class PageVO<T> {
    private List<T> items;  //当前页的每条数据的详细数据
    private long total;     //总记录数
    private long page;      //当前页的记录数
    private long pages;     //一共有多少页，向上取整
    private long size;      //每页规定有多少条数据



    public static <T> PageVO<T> of(IPage<T> page) {
        PageVO<T> VO = new PageVO<T>();
        VO.setItems(page.getRecords());
        VO.setTotal(page.getTotal());
        VO.setPages(page.getPages());
        VO.setSize(page.getSize());
        VO.setPage(page.getCurrent());
        return VO;
    }

}
