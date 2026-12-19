USE smart_attendance;
CREATE TABLE IF NOT EXISTS sys_department (
  id int auto_increment primary key COMMENT '编号',
  name varchar(40) not null unique COMMENT '名称'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门';
CREATE TABLE IF NOT EXISTS sys_role (
  id int auto_increment primary key COMMENT '编号',
  name varchar(20) not null unique COMMENT '角色名称',
  can_export tinyint default 0 COMMENT '报表权限'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';
CREATE TABLE IF NOT EXISTS file_attachment (
  id int auto_increment primary key COMMENT '编号',
  owner int not null COMMENT '上传人编号',
  mime varchar(60) COMMENT '文件类型',
  payload mediumblob COMMENT '二进制内容'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件';
CREATE TABLE IF NOT EXISTS sys_user (
  id int auto_increment primary key COMMENT '编号',
  account varchar(32) not null unique COMMENT '登录名',
  pwd varchar(150) not null COMMENT '盐及密码摘要',
  name varchar(40) not null COMMENT '姓名',
  dept int not null COMMENT '所属部门',
  rid int not null COMMENT '角色编号',
  active tinyint default 1 COMMENT '在职状态',
  phone varchar(30) COMMENT '联系方式',
  avatar int COMMENT '头像附件',
  since_day date not null COMMENT '入职日',
  until_day date COMMENT '停用日',
  foreign key(dept) references sys_department(id),
  foreign key(rid) references sys_role(id),
  foreign key(avatar) references file_attachment(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人员';
CREATE TABLE IF NOT EXISTS attendance_rule (
  id int auto_increment primary key COMMENT '编号',
  effective date not null unique COMMENT '生效日期',
  start_at time COMMENT '上班',
  end_at time COMMENT '下班',
  lunch time COMMENT '午休开始',
  resume_at time COMMENT '午休结束',
  grace int COMMENT '宽限分钟',
  weekdays varchar(7) COMMENT '工作日序号',
  absence time COMMENT '缺勤判定时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='规则版本';
CREATE TABLE IF NOT EXISTS holiday_calendar (
  id int auto_increment primary key COMMENT '编号',
  day_at date unique COMMENT '日期',
  name varchar(50) COMMENT '节假日'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='休息日';
CREATE TABLE IF NOT EXISTS attendance_record (
  id int auto_increment primary key COMMENT '编号',
  uid int not null COMMENT '人员',
  day_at date not null COMMENT '日期',
  tin time COMMENT '签到',
  tout time COMMENT '签退',
  flag varchar(80) COMMENT '异常备注',
  foreign key(uid) references sys_user(id),
  unique(uid,day_at),
  index ix_day(day_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打卡事实';
CREATE TABLE IF NOT EXISTS requests (
  id int auto_increment primary key COMMENT '编号',
  uid int not null COMMENT '申请人',
  kind varchar(10) COMMENT '申请类型',
  begin_at datetime COMMENT '开始或补卡时刻',
  finish_at datetime COMMENT '结束时刻',
  reason varchar(300) COMMENT '申请原因',
  proof int COMMENT '附件编号',
  state varchar(10) default '待审批' COMMENT '状态',
  created datetime default current_timestamp COMMENT '提交时间',
  foreign key(uid) references sys_user(id),
  foreign key(proof) references file_attachment(id),
  index ix_state(state,begin_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假与补卡';
CREATE TABLE IF NOT EXISTS approval_record (
  id int auto_increment primary key COMMENT '编号',
  req int unique COMMENT '申请编号',
  uid int COMMENT '处理人',
  decision varchar(10) COMMENT '处理结果',
  memo varchar(200) COMMENT '意见',
  original varchar(120) COMMENT '原签到与签退',
  created datetime default current_timestamp COMMENT '时间',
  foreign key(uid) references sys_user(id),
  foreign key(req) references requests(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批历史';
CREATE TABLE IF NOT EXISTS sys_notice (
  id int auto_increment primary key COMMENT '编号',
  title varchar(80) COMMENT '标题',
  body varchar(800) COMMENT '正文',
  pinned tinyint COMMENT '置顶',
  created datetime default current_timestamp COMMENT '发布时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告';
CREATE TABLE IF NOT EXISTS operation_log (
  id int auto_increment primary key COMMENT '编号',
  actor varchar(40) COMMENT '账号',
  action_name varchar(50) COMMENT '操作',
  outcome varchar(40) COMMENT '结果',
  cost bigint COMMENT '耗时毫秒',
  created datetime default current_timestamp COMMENT '发生时间',
  index ix_time(created)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作与登录日志';

