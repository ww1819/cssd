package com.cssd.sys;

import com.cssd.infra.mapper.CssdBillSeqMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class BillNoService {
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private final CssdBillSeqMapper seqMapper;

    public BillNoService(CssdBillSeqMapper seqMapper) {
        this.seqMapper = seqMapper;
    }

    @Transactional
    public String next(String prefix) {
        String day = LocalDate.now().format(DAY);
        int n = seqMapper.nextNo(prefix, day);
        return prefix + day + String.format("%04d", n);
    }

    /** 回收单号：HSC-yyyyMMdd0001（日期后流水无横杠，按日前缀自增） */
    @Transactional
    public String nextRecycleHsc() {
        String day = LocalDate.now().format(DAY);
        int n = seqMapper.nextNo("HSC", day);
        return "HSC-" + day + String.format("%04d", n);
    }

    /** 发放申请单号：FF-yyyyMMdd0001 */
    @Transactional
    public String nextDistApplyFf() {
        String day = LocalDate.now().format(DAY);
        int n = seqMapper.nextNo("FFA", day);
        return "FF-" + day + String.format("%04d", n);
    }
}
