package com.interviewroadmap.identity.config;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
class HttpSessionConfiguration {

  @Bean
  TransactionOperations springSessionTransactionOperations(DataSource dataSource) {
    TransactionTemplate transactionTemplate =
        new TransactionTemplate(new JdbcTransactionManager(dataSource));
    transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    return transactionTemplate;
  }
}
