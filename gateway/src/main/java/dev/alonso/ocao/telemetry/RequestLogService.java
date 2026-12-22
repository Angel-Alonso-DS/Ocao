package dev.alonso.ocao.telemetry;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RequestLogService {
    public RequestLogService(RequestLogRepository requestLogRepository) {
        this.requestLogRepository = requestLogRepository;
    }

    private final RequestLogRepository requestLogRepository;

    public void save(RequestLog requestLog) {
        requestLogRepository.save(requestLog);
    }


}
