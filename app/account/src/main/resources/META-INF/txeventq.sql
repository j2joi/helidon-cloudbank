-- liquibase formatted sql

--changeset atael:1
grant execute on dbms_aq to cloudbank;
grant execute on dbms_aqadm to cloudbank;
grant execute on dbms_aqin to cloudbank;
grant execute on dbms_aqjms_internal to cloudbank;

--rollback revoke dbms_aq from ACCOUNT;
--rollback revoke dbms_aqadm from ACCOUNT;
--rollback revoke dbms_aqin from ACCOUNT;
--rollback revoke dbms_aqjms_internal from ACCOUNT;


--changeset atael:2 endDelimiter:/
begin
    -- deposits
    dbms_aqadm.create_queue_table(
            queue_table        => 'CLOUDBANK.deposits_qt',
            queue_payload_type => 'SYS.AQ$_JMS_TEXT_MESSAGE',
            multiple_consumers => false);
    dbms_aqadm.create_queue(
            queue_name         => 'CLOUDBANK.deposits',
            queue_table        => 'CLOUDBANK.deposits_qt');
    dbms_aqadm.start_queue(
            queue_name         => 'CLOUDBANK.deposits');
    -- clearances
    dbms_aqadm.create_queue_table(
            queue_table        => 'CLOUDBANK.clearances_qt',
            queue_payload_type => 'SYS.AQ$_JMS_TEXT_MESSAGE',
            multiple_consumers => false);
    dbms_aqadm.create_queue(
            queue_name         => 'CLOUDBANK.clearances',
            queue_table        => 'CLOUDBANK.clearances_qt');
    dbms_aqadm.start_queue(
            queue_name         => 'CLOUDBANK.clearances');
end;
/

--rollback exec DBMS_AQADM.DROP_QUEUE_TABLE(queue_table => 'ACCOUNT.clearances_qt', force => TRUE);
--rollback exec DBMS_AQADM.DROP_QUEUE_TABLE(queue_table => 'ACCOUNT.deposits_qt', force => TRUE);