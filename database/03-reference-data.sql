USE smart_attendance;
INSERT IGNORE INTO sys_role VALUES(1,'系统管理员',1),(2,'部门负责人',1),(3,'普通员工',0);
INSERT IGNORE INTO attendance_rule VALUES(1,'2000-01-01','09:00','18:00','12:00','13:00',5,'12345','18:00');
