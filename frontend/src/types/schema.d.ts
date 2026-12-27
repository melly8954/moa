// npm run gen:api가 만든 파일이다. 손으로 고치지 않는다 (scripts/gen-api.mjs)

export interface paths {
    "/api/v1/users/me/profile": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 프로필
         * @description 프로필을 아직 만들지 않았으면 기본값. 관리자 계정은 A201
         */
        get: operations["getMyProfile"];
        /**
         * 프로필 저장
         * @description 닉네임·게임 정보를 뺀 모든 칸을 보낸 값으로 바꾼다. 칸 오류는 V001, 관리자 계정은 A201
         */
        put: operations["saveProfile"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 내 비밀번호 바꾸기
         * @description 바꾸면 비밀번호 변경 요구(passwordChangeRequired)가 풀린다. 현재 비밀번호가 틀리거나 새 비밀번호가 같으면 V001, 비밀번호가 없는 계정(소셜)은 B001
         */
        put: operations["changePassword"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/nickname": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 닉네임 바꾸기
         * @description 지금과 같으면 그대로. 규칙 V001, 변경 제한 기간 안 B202(다시 바꿀 수 있는 시각은 프로필 조회의 nicknameChangeableAt), 태그가 다 차면 B201, 관리자 계정은 A201
         */
        put: operations["changeNickname"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 숏폼 상세
         * @description 처리 중·실패는 올린 사람만. 없거나 볼 수 없으면 R001
         */
        get: operations["get"];
        /**
         * 숏폼 고치기
         * @description 설명·게임·포지션만. 내 숏폼이 아니면 A702
         */
        put: operations["modify"];
        post?: never;
        /**
         * 숏폼 지우기
         * @description 영상 파일·좋아요·조회 기록을 함께 지운다. 내 숏폼이 아니면 A702
         */
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms/{id}/like": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 좋아요 누르기
         * @description 이미 눌렀으면 그대로. 관리자 계정 A701
         */
        put: operations["like"];
        post?: never;
        /**
         * 좋아요 취소
         * @description 누르지 않았으면 그대로
         */
        delete: operations["unlike"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 파티 상세
         * @description 비공개 파티는 멤버만. 없거나 해산했거나 멤버가 아닌 회원의 비공개 파티면 R001
         */
        get: operations["get_1"];
        /**
         * 파티 정보 고치기
         * @description 방장만(A101). 인원이 지금보다 작으면 B109, 차지된 포지션을 빼거나 줄이면 B110, 멤버가 있는 포지션 파티의 게임 바꾸기는 B111
         */
        put: operations["modify_1"];
        post?: never;
        /**
         * 파티 해산
         * @description 방장만(A101). 멤버와 대기 신청이 사라지고 그 회원들에게 알린다
         */
        delete: operations["dissolve"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/join-policy": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 참가 방식 바꾸기
         * @description 방장만(A101). 승인에서 바뀌면 대기 신청을 모두 취소한다
         */
        put: operations["changeJoinPolicy"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notifications/{id}/read": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 알림 읽음
         * @description 이미 읽었으면 그대로. 내 알림이 아니거나 없으면 R001
         */
        put: operations["read"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notifications/read-all": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** 모두 읽음 */
        put: operations["readAll"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notices/seen": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 공지 목록 확인
         * @description 지금(서버 시각)을 공지 목록을 마지막으로 연 시각으로 기록한다
         */
        put: operations["markSeen"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 길드 상세
         * @description 초대 전용 길드는 길드원만. 없거나 해산했거나 볼 수 없으면 R001. 채널은 길드원에게만 싣는다
         */
        get: operations["get_2"];
        /**
         * 길드 정보 고치기
         * @description 길드장만(A601). 이름 겹침 B601. 승인에서 다른 방식으로 바꾸면 대기 신청을 취소한다
         */
        put: operations["modify_2"];
        post?: never;
        /**
         * 길드 해산
         * @description 길드장만(A601). 길드원과 대기 신청자에게 알린다
         */
        delete: operations["disband"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/members/{userId}/role": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 역할 바꾸기
         * @description 길드장만(A601). MANAGER 또는 MEMBER. 자기 자신 B616
         */
        put: operations["changeRole"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/channels/{channelId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 채널 이름 바꾸기
         * @description 길드장·운영진만(A602). 없는 채널 R001, 이름 겹침 B613
         */
        put: operations["rename"];
        post?: never;
        /**
         * 채널 지우기
         * @description 길드장·운영진만(A602). 없는 채널 R001, 마지막 채널 B614
         */
        delete: operations["delete_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{userId}/roles": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 사용자의 역할
         * @description 없는 사용자 R001
         */
        get: operations["getRolesOfUser"];
        /**
         * 사용자의 역할 바꾸기
         * @description 보낸 역할로 통째로 바꾼다. 다음 요청부터 바로 반영된다. 없는 사용자·역할 R001, 주거나 빼는 역할을 다룰 수 없으면 A005. moa: 대상이 회원이면 B001, 최고 관리자가 0명이 되면 B001. 최고 관리자 역할을 고르면 그 역할만 남는다. 사용자 관리 드로어도 쓴다
         */
        put: operations["replaceRolesOfUser"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 사용자 하나
         * @description 없으면 R001
         */
        get: operations["get_3"];
        /**
         * 사용자 정보 바꾸기
         * @description 이름. 없으면 R001, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005
         */
        put: operations["rename_1"];
        post?: never;
        /**
         * 사용자 지우기
         * @description 소프트 삭제, 모든 기기에서 로그아웃. 같은 아이디로 다시 만들 수 있다. 자기 자신 B001, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자가 0명이 되면 B001. 지운 계정의 역할도 뺀다. moa 018: 사유 필수(2~200자, V001 칸 reason). 저장된 뒤 받는 주소가 있으면 알림 메일. moa 021: 영구 정지 계정은 A407(먼저 정지를 푼다)
         */
        delete: operations["delete_2"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/role": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 계정 종류 바꾸기
         * @description moa: 회원(USER)·관리자 계정(ADMIN). 자기 자신 B001, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자가 0명이 되면 B001. 회원으로 바꾸면 역할을 모두 빼고, 바뀌면 모든 기기에서 로그아웃시킨다
         */
        put: operations["changeRole_1"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/lock": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 잠그기
         * @description 로그인·토큰 재발급을 막고 모든 기기에서 로그아웃시킨다. 자기 자신 B001, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자가 0명이 되면 B001
         */
        put: operations["lock"];
        post?: never;
        /**
         * 잠금 풀기
         * @description 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005
         */
        delete: operations["unlock"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/roles/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 역할 하나
         * @description 없으면 R001
         */
        get: operations["getRole"];
        /**
         * 역할 바꾸기
         * @description 이름·설명·권한을 바꾼다 (코드는 그대로). 없으면 R001, 등록되지 않은 권한 V001, 다룰 수 없는 역할·권한 A005. moa: 최고 관리자 역할은 B001
         */
        put: operations["modify_3"];
        post?: never;
        /**
         * 역할 지우기
         * @description 소프트 삭제. 이 역할을 가진 사용자에게서도 빠진다. 없으면 R001, 다룰 수 없는 역할 A005. moa: 최고 관리자 역할은 B001
         */
        delete: operations["delete_3"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/popups/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 팝업 하나
         * @description 없으면 R001
         */
        get: operations["get_4"];
        /**
         * 팝업 고치기
         * @description 모든 칸을 바꾼다. 없으면 R001
         */
        put: operations["modify_4"];
        post?: never;
        /**
         * 팝업 지우기
         * @description 소프트 삭제. 본문 이미지는 임시로 돌아가 정리된다. 없으면 R001
         */
        delete: operations["delete_4"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/popups/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 여러 팝업 켜기·끄기
         * @description 하나라도 없으면 R001이고 아무것도 바꾸지 않는다
         */
        put: operations["setEnabled"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/notices/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 공지 하나
         * @description 없으면 R001
         */
        get: operations["get_5"];
        /**
         * 공지 고치기
         * @description 제목과 본문. 상태와 게시 시각은 그대로다. 없으면 R001
         */
        put: operations["modify_5"];
        post?: never;
        /**
         * 공지 지우기
         * @description 소프트 삭제. 본문 이미지는 임시로 돌아가 정리된다. 없으면 R001
         */
        delete: operations["delete_5"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/notices/{id}/pin": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 공지 고정·풀기
         * @description 없으면 R001
         */
        put: operations["pin"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/menus/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 메뉴 바꾸기
         * @description 없는 메뉴 R001, 그 밖의 오류는 만들기와 같다. 자기 자신을 부모로, 하위 메뉴가 있는 메뉴의 대상 바꾸기 B001
         */
        put: operations["modify_6"];
        post?: never;
        /**
         * 메뉴 지우기
         * @description 소프트 삭제. 하위 메뉴가 있으면 B001
         */
        delete: operations["delete_6"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/menus/order": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 순서 한 번에 바꾸기
         * @description 보낸 메뉴의 부모와 순서를 한 트랜잭션으로 바꾼다. 하나라도 틀리면 아무것도 바꾸지 않는다. 묶음 메뉴를 하위로, 대상이 다른 부모 아래로 옮기면 B001
         */
        put: operations["reorder"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/menus/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 사용 여부 한꺼번에 바꾸기
         * @description moa (specs/001-admin-menus FR-010): 한 트랜잭션. 없는 메뉴가 하나라도 있으면 R001, 아무것도 바꾸지 않는다
         */
        put: operations["setEnabled_1"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/inquiries/{id}/answer": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 답변 쓰기·고치기
         * @description 처음 답변이면 답변 완료가 되고 회원에게 알림(INQUIRY_ANSWERED)이 간다. 고치면 알림은 다시 가지 않는다. 없으면 R001
         */
        put: operations["answer"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/forbidden-words/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 금칙어 수정
         * @description 오류는 추가와 같다. 없으면 R001
         */
        put: operations["update"];
        post?: never;
        /**
         * 금칙어 삭제
         * @description 하드 삭제. 작업 이력에 키워드가 남는다. 없으면 R001
         */
        delete: operations["delete_7"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/faqs/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * FAQ 하나
         * @description 없으면 R001
         */
        get: operations["get_6"];
        /**
         * FAQ 고치기
         * @description 모든 칸을 바꾼다. 없으면 R001, 분류를 바꿀 때 고를 수 없는 분류면 V001
         */
        put: operations["modify_7"];
        post?: never;
        /**
         * FAQ 지우기
         * @description 소프트 삭제. 답 이미지는 임시로 돌아가 정리된다. 없으면 R001
         */
        delete: operations["delete_8"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/faqs/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 여러 FAQ 켜기·끄기
         * @description 하나라도 없으면 R001이고 아무것도 바꾸지 않는다
         */
        put: operations["setEnabled_2"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/{groupCode}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * moa: 코드 그룹 바꾸기
         * @description 이름, 설명, 사용 여부. 그룹 코드는 바꾸지 않는다
         */
        put: operations["modifyGroup"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/{groupCode}/codes/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 코드 바꾸기
         * @description 이름, 정렬 순서(moa: 비우면 그대로), 사용 여부
         */
        put: operations["modifyCode"];
        post?: never;
        /**
         * moa: 사용 안 함 코드 지우기
         * @description 사용 안 함 항목만 지운다(소프트 삭제). 사용 중이면 B001, 없으면 R001 (specs/004-admin-codes FR-008)
         */
        delete: operations["deleteCode"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/{groupCode}/codes/order": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * moa: 그룹 안 순서 한꺼번에
         * @description 다른 그룹의 코드가 섞이면 R001, 아무것도 바꾸지 않는다
         */
        put: operations["reorder_1"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/{groupCode}/codes/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * moa: 그룹 안 여러 항목 사용 여부
         * @description 하나라도 없으면 R001, 아무것도 바꾸지 않는다
         */
        put: operations["setEnabled_3"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/order": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * moa: 그룹 순서 한꺼번에
         * @description 없는 그룹이 섞이면 R001, 아무것도 바꾸지 않는다 (specs/004-admin-codes FR-005)
         */
        put: operations["reorderGroups"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/banners/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 배너 하나
         * @description 없으면 R001
         */
        get: operations["get_7"];
        /**
         * 배너 고치기
         * @description 모든 칸을 바꾼다. 빠진 이미지는 정리된다. 없으면 R001
         */
        put: operations["modify_8"];
        post?: never;
        /**
         * 배너 지우기
         * @description 소프트 삭제. 이미지는 임시로 돌아가 정리된다. 없으면 R001
         */
        delete: operations["delete_9"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/banners/enabled": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 여러 배너 켜기·끄기
         * @description 하나라도 없으면 R001이고 아무것도 바꾸지 않는다
         */
        put: operations["setEnabled_4"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/withdrawal": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 회원 탈퇴
         * @description 확인 문구가 다르면 V001(칸 confirmation), 비밀번호가 있는 계정의 비밀번호가 틀리면 V001(칸 password), 관리자 계정은 A201, 영구 정지 중이면 A407(moa 021, 입력을 보기 전). 성공하면 리프레시 쿠키를 지우고 완전 삭제 예정 시각을 준다. 이미 탈퇴한 요청이 겹치면 처음 시각으로 답한다
         */
        post: operations["withdraw"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/social-accounts/{provider}/link": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 연결 시작
         * @description LINK oauth_state 쿠키를 심고 이동할 주소를 준다. GET으로 시작하지 않는다. 관리자·운영자 A010, 이미 연결 B001, 꺼진 제공자 A008 (결정 D9)
         */
        post: operations["start"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/social-accounts/{provider}/complete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 연결 마치기
         * @description 콜백이 심은 oauth_connect 쿠키의 회원이 지금 로그인한 회원일 때만 연결한다(연결 CSRF 막기). 성공하면 쿠키를 지운다. 쿠키 없음·만료·다른 회원 A009, A010, A012 다른 회원에 연결됨, A015 이메일을 다른 회원이 씀
         */
        post: operations["complete"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 숏폼 목록
         * @description 공개된 숏폼. LATEST는 최근 순(홈 세로 피드), POPULAR는 지난 7일 좋아요 많은 순. 다음 묶음은 nextCursor로
         */
        get: operations["list"];
        put?: never;
        /**
         * 숏폼 올리기
         * @description MP4·MOV·WebM, 3~60초, 200MB. 처리 중으로 생기고 끝나면 알림이 간다. 칸 V001, 형식 B701, 길이 B702, 크기 B703, 하루 10개 B704, 관리자 계정 A701
         */
        post: operations["upload"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms/{id}/views": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 조회 남기기
         * @description 화면이 2초 넘게 재생한 뒤 한 번 보낸다. 같은 사람은 하루 1회, 올린 사람 본인은 세지 않는다. 로그인하지 않았으면 브라우저가 만든 값을 X-Viewer-Key에 싣는다
         */
        post: operations["view"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/rich-text/images": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 본문 이미지 올리기
         * @description png, jpg, gif, webp만 (파일 내용으로 판별, SVG 안 됨). 크기 초과·형식 오류·빈 파일 V001. 올린 이미지는 임시이고, 글을 저장할 때 본문에 쓰이면 남는다
         */
        post: operations["upload_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 모집 페이지
         * @description 모집 중인 공개·승인 파티만 최신순. 모드만 주고 게임이 없으면 V001
         */
        get: operations["getPage"];
        put?: never;
        /**
         * 파티 만들기
         * @description 만든 회원이 방장이다. 칸이 잘못되면 V001, 이미 파티에 속하면 B103, 관리자 계정은 A103
         */
        post: operations["create"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/reopen": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 모집 다시 열기
         * @description 방장만(A101). 정원이 찼으면 B101
         */
        post: operations["reopen"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/messages": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 메시지 목록
         * @description 오래된 것부터. before가 있으면 그 앞, after가 있으면 그 뒤(다시 연결된 뒤), 둘 다 없으면 마지막 size개. 멤버가 아니면 A102, 해산했으면 R001
         */
        get: operations["getPage_1"];
        put?: never;
        /**
         * 메시지 보내기
         * @description 1~500자. 커밋 뒤 파티 주소로 보낸다. 멤버가 아니면 A102, 해산했으면 R001, 5초에 5개를 넘으면 B116
         */
        post: operations["send"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 공개 파티 참가
         * @description B101 정원, B102 마감, B103 이미 속함, B104 참가 제한, B105 포지션 참, B106 포지션 필요, B112 공개가 아님, A103 관리자 계정
         */
        post: operations["join"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/join-requests": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 신청 목록
         * @description 방장만(A101). 대기 중인 것만 신청순
         */
        get: operations["getPending"];
        put?: never;
        /**
         * 참가 신청
         * @description 승인 파티만(B112). B101 정원, B102 마감, B103 이미 속함, B104 참가 제한, B105·B106 포지션, B108 대기 중인 신청 있음
         */
        post: operations["apply"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/join-requests/{joinRequestId}/reject": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 신청 거절
         * @description 방장만(A101). 그 회원은 이 파티에 다시 들어오지 못한다. 대기 중이 아니면 R001
         */
        post: operations["reject"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/join-requests/{joinRequestId}/approve": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 신청 승인
         * @description 방장만(A101). 마감 중에도 자리가 있으면 된다. B101 정원, B105 포지션 참, B103 그사이 다른 파티에 들어감, 대기 중이 아니면 R001
         */
        post: operations["approve"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/invite-code": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 초대 링크 새로 만들기
         * @description 방장만(A101). 이전 링크는 더 쓰지 못한다
         */
        post: operations["regenerateInviteCode"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/invitations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 회원 초대
         * @description 방장, 공개 파티면 멤버도. A102 멤버 아님, A101 승인·비공개 파티의 방장 아닌 멤버, R001 해산·없는 회원·관리자 계정, B114 이미 멤버이거나 대기 초대가 있음, B104 참가 제한, B115 24시간 안에 거절당함
         */
        post: operations["invite"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/close": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 모집 마감
         * @description 방장만(A101). 자리가 나도 저절로 다시 열리지 않는다
         */
        post: operations["close"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/invites/{code}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 초대 링크로 입장
         * @description 참가 방식과 상관없이 바로 멤버가 된다. B107 유효하지 않은 초대, 그 밖의 오류는 참가와 같다
         */
        post: operations["joinByInvite"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/invitations/{invitationId}/decline": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 받은 초대 거절
         * @description 초대한 쪽에 알리지 않는다. R001 없거나 남의 초대, B107 끝났거나 만료·해산
         */
        post: operations["decline"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/invitations/{invitationId}/accept": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 받은 초대 수락
         * @description 참가 방식과 상관없이 바로 멤버가 된다. R001 없거나 남의 초대, B107 끝났거나 만료·해산이거나 방장 아닌 멤버의 초대인데 파티가 공개가 아님, 그 밖의 오류는 초대 링크 입장과 같다
         */
        post: operations["accept"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notifications/push-subscriptions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이 브라우저 구독 저장
         * @description 같은 endpoint면 내 것으로 바꾼다
         */
        post: operations["subscribe"];
        /**
         * 이 브라우저 구독 지우기
         * @description 끄기와 로그아웃 전에 부른다. 없으면 그대로
         */
        delete: operations["unsubscribe"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/inquiries": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 문의 쓰기
         * @description 첨부는 본문 이미지 올리기로 받은 주소, 다섯 장까지. 고를 수 없는 분류나 올리지 않은 이미지면 V001
         */
        post: operations["create_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 길드 찾기
         * @description 공개·승인 길드만 길드원 많은 순, 같으면 최근 만든 순. 이름 일부와 게임으로 거른다
         */
        get: operations["search"];
        put?: never;
        /**
         * 길드 만들기
         * @description 만든 회원이 길드장이고 "일반" 채널이 생긴다. 칸이 잘못되면 V001, 이름 겹침 B601, 길드 5개 B603, 관리자 계정은 A604
         */
        post: operations["create_2"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/owner": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 길드장 넘기기
         * @description 길드장만(A601). 넘기면 운영진이 된다. 자기 자신 B616
         */
        post: operations["transferOwner"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 가입
         * @description 공개 길드에 바로 가입한다. 승인 길드 B606, 초대 전용 R001, 참가 제한 B605, 이미 길드원 B604, 정원 B602, 길드 5개 B603
         */
        post: operations["join_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/join-requests": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 신청 목록
         * @description 길드장·운영진만(A602). 대기 신청을 신청순으로
         */
        get: operations["list_1"];
        put?: never;
        /**
         * 가입 신청
         * @description 승인 길드만. 공개 길드 B606, 초대 전용 R001, 참가 제한 B605, 이미 길드원 B604, 정원 B602, 대기 신청 B607, 거절된 날 B608
         */
        post: operations["apply_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/join-requests/{requestId}/reject": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 신청 거절
         * @description 길드장·운영진만(A602). 대기 신청이 아니면 R001. 그 회원은 다음 날부터 다시 신청할 수 있다
         */
        post: operations["reject_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/join-requests/{requestId}/approve": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 신청 받기
         * @description 길드장·운영진만(A602). 대기 신청이 아니면 R001. 정원 B602, 신청자가 길드 5개 B603
         */
        post: operations["approve_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/invitations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 회원 초대
         * @description 길드장·운영진만(A602). 없거나 탈퇴했거나 관리자 계정이면 R001, 이미 길드원이거나 대기 초대가 있으면 B610, 24시간 안에 거절당함 B618
         */
        post: operations["invite_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/channels": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 채널 만들기
         * @description 길드장·운영진만(A602). 20개 B612, 이름 겹침 B613
         */
        post: operations["create_3"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/channels/{channelId}/messages": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 메시지 목록
         * @description 오래된 것부터. before가 있으면 그 앞, after가 있으면 그 뒤(다시 연결된 뒤), 둘 다 없으면 마지막 size개. 길드원이 아니면 A603, 지운 채널 R001
         */
        get: operations["getPage_2"];
        put?: never;
        /**
         * 메시지 보내기
         * @description 1~1000자. 커밋 뒤 길드 주소로 보낸다. 길드원이 아니면 A603, 지운 채널 R001, 한 길드에 5초에 5개를 넘으면 B617
         */
        post: operations["send_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/invitations/{invitationId}/decline": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 초대 거절
         * @description 초대한 쪽에 알리지 않는다. 없거나 남의 초대 R001, 끝난 초대 B609
         */
        post: operations["decline_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/invitations/{invitationId}/accept": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 초대 수락
         * @description 참가 방식과 상관없이 바로 길드원이 된다. 없거나 남의 초대 R001, 끝났거나 만료됐거나 해산한 길드 B609, 정원 B602, 길드 5개 B603
         */
        post: operations["accept_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/token/refresh": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 토큰 재발급
         * @description 리프레시 토큰으로 액세스 토큰을 다시 받는다. 리프레시 토큰도 새 것으로 바뀐다
         */
        post: operations["refresh"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/sign-up": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 계정 만들기
         * @description email_signup 쿠키의 이메일로 회원을 만들고 로그인시킨다. 응답은 로그인과 같다. 성공하면 email_signup 쿠키를 지운다
         */
        post: operations["signUp"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/sign-up/email-codes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 코드 받기
         * @description 새 이메일과 아이디·비밀번호를 더할 수 있는 소셜 회원 이메일이면 코드 메일, 그 밖에 이미 쓰이면(회원 이메일·탈퇴 유예·더할 수 없는 회원) 안내 메일을 보낸다. 응답은 같다 (FR-005)
         */
        post: operations["requestCode"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/sign-up/email-codes/verify": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 코드 확인
         * @description 맞으면 email_signup 쿠키(30분)를 심고 다음 화면(next)을 알린다. 다음 화면은 코드를 맞힌 시점의 이메일 주인으로 정한다
         */
        post: operations["verifyCode"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/sign-up/credentials": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 소셜 계정에 아이디·비밀번호 더하기
         * @description 코드 확인의 next가 ADD_CREDENTIALS일 때 그 소셜 회원에 아이디·비밀번호와 회원 이메일을 더하고 로그인시킨다. 새 회원을 만들지 않는다. 성공하면 email_signup 쿠키를 지운다 (FR-025)
         */
        post: operations["addCredentials"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/recovery": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 복구 안내
         * @description 완전 삭제 예정 시각. 복구 쿠키가 없거나 맞지 않으면 A403, 유예가 지났으면 A402
         */
        get: operations["getRecovery"];
        put?: never;
        /**
         * 복구
         * @description 탈퇴 전 그대로 돌아오고 로그인과 같은 토큰을 준다. 복구 쿠키를 지운다. 쿠키가 없거나 맞지 않으면(이미 복구함·다시 탈퇴함) A403, 잠겼으면 A007, 유예가 지났으면 A402
         */
        post: operations["recover"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/password-reset": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 새 비밀번호 저장
         * @description password_reset 쿠키의 회원 비밀번호를 바꾸고, 다른 기기 로그인을 모두 끊고, 비밀번호 변경 요구를 푼다. 성공하면 쿠키를 지운다
         */
        post: operations["reset"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/password-reset/email-codes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 코드 받기
         * @description 재설정할 수 있는 회원이면 코드 메일을 보낸다. 응답은 계정 유무와 같다 (FR-014)
         */
        post: operations["requestCode_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/password-reset/email-codes/verify": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 코드 확인
         * @description 맞으면 아이디를 주고 password_reset 쿠키(30분)를 심는다
         */
        post: operations["verifyCode_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/sign-up": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 가입
         * @description oauth_signup 쿠키의 소셜 계정으로 닉네임·약관 동의를 받아 회원을 만들고 로그인시킨다. 응답은 로그인과 같다. 성공하면 oauth_signup 쿠키를 지운다
         */
        post: operations["signUp_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/link": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 연동 대기
         * @description oauth_link 쿠키가 가리키는 계정의 아이디와 제공자. 연동 화면이 보인다. 이메일은 싣지 않는다 (010 FR-016)
         */
        get: operations["linkPending"];
        put?: never;
        /**
         * 연동
         * @description oauth_link 쿠키의 계정 비밀번호를 한 번 맞히면 소셜 계정을 그 계정에 잇고 로그인시킨다. 비밀번호 실패는 아이디·비밀번호 로그인과 합쳐 센다(019 임시 잠금). 성공하면 oauth_link 쿠키를 지운다 (010 FR-016)
         */
        post: operations["link"];
        /**
         * 연동 버리기
         * @description oauth_link 쿠키를 지운다. 연동 화면의 취소가 부른다. 연결도 회원도 만들지 않는다 (010 FR-016, US6-AC7). moa 022: 코드 연동의 "내 계정이 아니에요"도 이것이다 (022 US3-AC5)
         */
        delete: operations["discardLink"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/link/verified": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 코드로 연동
         * @description moa 022: oauth_link 쿠키(method CODE)의 계정에 이메일 코드로 확인한 소셜 계정을 잇고 로그인시킨다. 응답은 로그인과 같다. 성공하면 oauth_link 쿠키를 지운다 (022 US3-AC3)
         */
        post: operations["linkVerified"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/email-code": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 이메일 확인 대기
         * @description moa 022: oauth_email 쿠키의 이메일과 제공자. 이메일 확인 화면이 보인다. 같은 소셜 계정으로 코드를 이미 맞힌 가입 대기가 있으면 next=SIGN_UP (022 US1-AC8)
         */
        get: operations["emailPending"];
        put?: never;
        /**
         * 이메일 확인 코드 받기
         * @description moa 022: oauth_email 쿠키의 이메일로 확인 코드를 보낸다(다시 받기도 같다). 그 이메일을 쓰는 회원이 있든 없든 응답이 같다 (022 FR-003·FR-005)
         */
        post: operations["requestEmailCode"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/email-code/verify": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이메일 확인 코드 확인
         * @description moa 022: 맞으면 oauth_email 쿠키를 지우고, 그 이메일을 쓰는 회원이 없으면 oauth_signup(30분)을, 코드로 연동할 수 있는 회원이면 oauth_link(method CODE, 10분)를 심는다 (022 US1-AC3, US3-AC1)
         */
        post: operations["verifyEmailCode"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/logout": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 로그아웃
         * @description 리프레시 토큰을 폐기한다. 토큰이 없거나 이미 폐기됐어도 성공한다
         */
        post: operations["logout"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/login": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 로그인
         * @description 아이디·비밀번호로 로그인한다. 웹은 리프레시 토큰을 HttpOnly 쿠키로, 앱은 본문으로 받는다
         */
        post: operations["login"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 사용자 목록
         * @description 최신순 페이징. 지운 사용자와 시스템 계정은 빠진다. moa: 역할, 최고 관리자, 요청한 사람이 다룰 수 없는 이유(protection). moa 018: deleted=true면 파기 예정 계정(스스로 탈퇴했거나 관리자가 지움, 파기 전)만, 요청 시각 최신순. pending으로 상태를 거른다(WITHDRAWAL·DELETION). moa 021: suspended=true면 지금 정지 중인 계정만. 행마다 지금 정지(suspension, 없으면 null)
         */
        get: operations["search_1"];
        put?: never;
        /**
         * 사용자 만들기
         * @description 임시 비밀번호로 만들고 응답에 한 번만 보인다. 아이디 형식 V001, 중복 R002. moa: 계정 종류 ADMIN(관리자 계정)도 사용자 관리 권한으로 만든다
         */
        post: operations["create_4"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/suspension": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 지금 정지
         * @description moa 021: 정지 중이면 종류·기간·시작·끝(영구면 null)·사유, 아니면 204
         */
        get: operations["current"];
        put?: never;
        /**
         * 정지
         * @description moa 021: 회원(USER)을 읽기 전용·접속 차단으로 1·3·7·30일 또는 영구 정지한다. 이미 정지 중이면 새 정지로 바꾼다. 입력이 틀리면 V001(칸 type·period·reason, 사유는 앞뒤 공백을 뺀 2~200자). 없는 회원 R001, 회원이 아니거나 시스템·탈퇴 유예·관리자가 지운 계정 B001. 접속 차단이면 모든 기기에서 로그아웃시킨다. 저장된 뒤 받는 주소가 있으면 알림 메일
         */
        post: operations["suspend"];
        /**
         * 정지 해제
         * @description moa 021: 지금 걸린 정지를 푼다. 정지 중이 아니면(없거나 끝 시각 지남) B001, 없는 회원 R001. 저장된 뒤 받는 주소가 있으면 알림 메일
         */
        delete: operations["release"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/restore": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 지운 사용자 복구
         * @description moa 018 (specs/018-member-withdrawal FR-026): 관리자가 지운 지 30일이 안 된 회원. 사유를 지우고 복구 메일. 지운 계정이 아님(지우지 않음·파기됨) R001, 30일 지남·관리자 계정 B401, 같은 아이디의 계정이 있음 B508. moa 2026-12-13: 본문 unlock이 true면 관리자 잠금도 같은 트랜잭션에서 푼다(없으면 잠금 그대로). 복구 메일은 잠금이 남으면 "아직 로그인이 제한돼 있다"로 간다
         */
        post: operations["restore"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/password-reset": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 비밀번호 초기화
         * @description 임시 비밀번호로 바꾸고 응답에 한 번만 보인다. 모든 기기에서 로그아웃시킨다. 비밀번호 없는 계정(소셜) B001, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005
         */
        post: operations["resetPassword"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 한꺼번에 지우기
         * @description moa (specs/002-admin-users FR-006): 한 트랜잭션. 지우기와 같이 소프트 삭제, 역할 빼기, 모든 기기에서 로그아웃. 없는 계정 R001, 다룰 수 없는 계정(나보다 권한이 많은 관리자 계정) A005, 최고 관리자 계정·자기 자신 B001이 하나라도 있으면 아무것도 지우지 않는다. moa 018: 사유 필수(모두 같은 사유), 회원마다 알림 메일. moa 021: 영구 정지 계정이 있으면 아무것도 지우지 않고 A407(details.ids)
         */
        post: operations["deleteAll"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/roles": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 역할 목록
         * @description 만든 순서대로. moa: 최고 관리자 역할이 맨 앞, 요청한 사람이 다룰 수 있는지(grantable·blockReason) (specs/003-admin-roles R18)
         */
        get: operations["getRoles"];
        put?: never;
        /**
         * 역할 만들기
         * @description 코드 형식·등록되지 않은 권한 V001, 내가 가지지 않은 권한 A005, 코드 중복 R002
         */
        post: operations["create_5"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/roles/{id}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 역할의 구성원
         * @description moa (FR-006): 아이디 순 쪽. keyword가 없으면 구성원만, 있으면 아이디·이름으로 관리자 계정과 구성원 여부. 지운 사용자·시스템 계정은 빠진다. 없는 역할 R001
         */
        get: operations["getMembers"];
        put?: never;
        /**
         * 구성원 더하기
         * @description moa (FR-006): 한 트랜잭션. 이미 구성원이면 그대로. 없는 역할·사용자 R001, 다룰 수 없는 역할 A005, 회원이나 (다른 역할에) 최고 관리자가 섞이면 B001 (아무도 더하지 않는다). 최고 관리자 역할에 더하면 그 계정의 다른 역할은 빠진다
         */
        post: operations["addMembers"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/roles/{id}/members/remove": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 구성원 빼기
         * @description moa (FR-006): 한 트랜잭션. 구성원이 아니면 그대로. 없는 역할·사용자 R001, 다룰 수 없는 역할 A005, 회원이 섞이거나 최고 관리자가 0명이 되면 B001 (아무도 빼지 않는다)
         */
        post: operations["removeMembers"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/roles/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 한꺼번에 지우기
         * @description moa (specs/003-admin-roles FR-005): 한 트랜잭션. 없는 역할 R001, 다룰 수 없는 역할 A005, 최고 관리자 역할 B001이 하나라도 있으면 아무것도 지우지 않는다
         */
        post: operations["deleteAll_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/popups": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 팝업 목록
         * @description 순서, 노출 시작이 늦은 것 순 페이징. 상태를 보내지 않으면 끝난 팝업은 뺀다
         */
        get: operations["search_2"];
        put?: never;
        /**
         * 팝업 등록
         * @description 내용은 걸러 저장한다. 끝 일시가 시작보다 앞이면 V001
         */
        post: operations["create_6"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/popups/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 여러 팝업 지우기
         * @description 하나라도 없으면 R001이고 아무것도 지우지 않는다
         */
        post: operations["deleteAll_2"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/notices": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 공지 목록
         * @description 임시 저장 포함, 고친 최신순 페이징
         */
        get: operations["search_3"];
        put?: never;
        /**
         * 공지 만들기
         * @description publish=true면 바로 게시, 아니면 임시 저장. 본문은 걸러 저장한다
         */
        post: operations["create_7"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/notices/{id}/publish": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 공지 게시
         * @description 임시 저장 공지를 게시한다. 이미 게시했으면 B001, 없으면 R001
         */
        post: operations["publish"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/notices/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 한꺼번에 지우기
         * @description specs/006-notices FR-001: 한 트랜잭션. 공지마다 지우기와 같다. 없는(지운) 공지가 하나라도 있으면 R001이고 아무것도 지우지 않는다
         */
        post: operations["deleteAll_3"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/menus": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 메뉴 트리 (사용 안 함 포함) */
        get: operations["getMenus"];
        put?: never;
        /**
         * 메뉴 만들기
         * @description 등록되지 않았거나 대상이 다른 연결 화면·공개 범위 V001, 없는 부모 R001, 3단계가 되는 부모 B001
         */
        post: operations["create_8"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/menus/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 한꺼번에 지우기
         * @description moa (FR-010): 소프트 삭제, 한 트랜잭션. 고른 것끼리 부모·자식이면 함께 지운다. 없는 메뉴 R001, 고르지 않은 하위 메뉴가 남는 묶음 B001 (아무것도 지우지 않는다)
         */
        post: operations["deleteAll_4"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/forbidden-words": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 금칙어 목록
         * @description 바꾼 시각 최신 순. 조건(keyword, type, action)은 모두 선택이고 함께 주면 AND
         */
        get: operations["getPage_3"];
        put?: never;
        /**
         * 금칙어 추가
         * @description 키워드가 비었거나 30자를 넘거나 맞춘 뒤 글자가 없으면 V001(keyword), 처리 방식 규칙에 안 맞으면 V001(action), 맞춘 값이 같은 키워드가 있으면 B901
         */
        post: operations["create_9"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/forbidden-words/bulk": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 금칙어 일괄 등록
         * @description 한 줄에 하나. 이미 있는 키워드·겹친 줄·글자가 없는 줄·30자 넘는 줄은 건너뛴다. 줄이 없거나 500줄을 넘으면 V001(text)이고 아무것도 등록하지 않는다
         */
        post: operations["bulkCreate"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/faqs": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * FAQ 목록
         * @description 전체(쪽 없음). 순서, 나중에 등록한 것 순
         */
        get: operations["search_4"];
        put?: never;
        /**
         * FAQ 등록
         * @description 답은 걸러 저장한다. 200개면 B301, 고를 수 없는 분류면 V001 (칸 categoryCode)
         */
        post: operations["create_10"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/faqs/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 여러 FAQ 지우기
         * @description 하나라도 없으면 R001이고 아무것도 지우지 않는다
         */
        post: operations["deleteAll_5"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 코드 그룹 목록 */
        get: operations["getGroups"];
        put?: never;
        /**
         * 코드 그룹 만들기
         * @description moa: 사용 중으로 만든다. 그룹 코드가 겹치면 R002 (specs/004-admin-codes FR-004)
         */
        post: operations["createGroup"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/{groupCode}/codes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 그룹의 코드 목록 (사용 안 함 포함) */
        get: operations["getCodes"];
        put?: never;
        /**
         * 코드 만들기
         * @description 그룹이 없으면 R001, 같은 코드가 있으면 R002. moa: 코드를 비우면 자동 순번, 순서를 비우면 맨 뒤
         */
        post: operations["createCode"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/banners": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 배너 목록
         * @description 순서, 노출 시작이 늦은 것 순 페이징. 상태를 보내지 않으면 끝난 배너는 뺀다
         */
        get: operations["search_5"];
        put?: never;
        /**
         * 배너 등록
         * @description 이미지는 rich-text 이미지 올리기로 받은 주소. GIF, 없는 이미지, 끝 일시가 시작보다 앞이면 V001
         */
        post: operations["create_11"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/banners/bulk-delete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 여러 배너 지우기
         * @description 하나라도 없으면 R001이고 아무것도 지우지 않는다
         */
        post: operations["deleteAll_6"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 정보
         * @description 로그인한 사용자의 정보. 화면이 로그인 상태와 역할을 확인할 때 쓴다
         */
        get: operations["me"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/suspension": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 정지
         * @description 정지 중이면 종류·끝 시각(영구면 null)·사유·운영 이메일, 아니면 204
         */
        get: operations["mine"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/social-accounts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 소셜 연결
         * @description 켜진 제공자 중 연결된 것과 비밀번호 유무. 관리자·운영자 A010
         */
        get: operations["list_2"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/permissions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 권한
         * @description 로그인한 사용자의 권한 키. 화면이 버튼·메뉴를 숨길 때 쓴다 (API 보호는 서버가 따로 한다)
         */
        get: operations["myPermissions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/terms": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 현재 약관 버전
         * @description 필수 약관(SERVICE, PRIVACY)마다 현재 버전. 문안은 프론트가 버전으로 고른다
         */
        get: operations["current_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms/{id}/video": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 숏폼 영상
         * @description H.264 MP4. Range 요청을 받는다. hd가 없으면 sd를 준다. 공개되지 않았으면 R001
         */
        get: operations["video"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms/{id}/thumbnail": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 숏폼 썸네일
         * @description JPEG. 공개되지 않았으면 R001
         */
        get: operations["thumbnail"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/shortforms/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 숏폼
         * @description 처리 중·실패를 포함한 모든 내 숏폼, 최근 순
         */
        get: operations["mine_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/rich-text/images/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 본문 이미지 보여 주기
         * @description 로그인 없이 연다. 없으면 R001
         */
        get: operations["show"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/profile/avatars": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 기본 아바타 목록
         * @description 로그인한 누구나 부를 수 있다
         */
        get: operations["getAvatars"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 파티
         * @description 지금 속한 파티와 대기 중인 신청. 관리자 계정은 A103
         */
        get: operations["me_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/invites/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 초대 미리보기
         * @description 로그인 없이 연다. 없는 링크, 바뀐 링크, 해산한 파티면 B107
         */
        get: operations["getInvite"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/invitations/{invitationId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 받은 초대의 파티
         * @description 수락 창에서 포지션·티어 조건을 보인다. R001 없거나 남의 초대, B107 끝났거나 만료·해산
         */
        get: operations["getParty"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 알림 목록
         * @description 최신순 페이징. 벨 펼침은 size=10
         */
        get: operations["getPage_4"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notifications/unread-count": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 안 읽은 알림 수 */
        get: operations["unreadCount"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notifications/push/public-key": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 브라우저 알림 공개 키
         * @description 웹 푸시를 끈 서버면 publicKey가 없다
         */
        get: operations["pushPublicKey"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notices": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 공지 목록
         * @description 게시한 공지만. 고정 먼저, 그다음 게시 최신순
         */
        get: operations["getPage_5"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notices/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 공지 하나
         * @description 게시한 공지만. 임시 저장·지운 공지·없는 공지는 R001
         */
        get: operations["get_8"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/notices/new": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 새 공지 여부
         * @description 공지 목록을 마지막으로 연 뒤 게시된 공지가 있나. 연 적이 없으면 게시한 공지가 하나라도 있나
         */
        get: operations["hasNew"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/menus/user": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 사용자 메뉴
         * @description moa: 사용자 셸 메뉴 (대상 USER, specs/001-admin-menus FR-007). 로그인하지 않아도 부른다. 공개 범위가 PUBLIC이면 모두가, MEMBER면 로그인한 사용자만 본다
         */
        get: operations["user"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/menus/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 메뉴
         * @description 사용 중인 관리 메뉴 트리 (2단계, moa: 대상 ADMIN만). moa: 관리자 계정은 권한과 상관없이 모두 받고 메뉴마다 accessible(연결 화면의 권한이 있는가)을 받는다. 회원은 빈 목록이다. 하위 메뉴가 없는 묶음 메뉴는 빠진다 (specs/001-admin-menus FR-002, 2026-11-22)
         */
        get: operations["me_2"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/members/search": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 닉네임으로 회원 찾기
         * @description 닉네임이 그 글자로 시작하는 회원. 나, 관리자 계정, 탈퇴한 회원은 빠진다. 비었거나 20자를 넘으면 V001
         */
        get: operations["search_6"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/legal/{document}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 지금 시행 중인 문서
         * @description 지금 버전 전문, 시행일이 가장 이른 예정 버전, 버전 목록. 지금 버전은 요청 때의 한국 날짜로 고른다
         */
        get: operations["document"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/legal/{document}/versions/{version}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 문서 버전 하나
         * @description 예전·지금·예정 버전 전문과 상태, 지금 시행 중인 버전 이름
         */
        get: operations["version"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/inquiries/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 문의 하나
         * @description 없거나 남의 문의면 R001
         */
        get: operations["get_9"];
        put?: never;
        post?: never;
        /**
         * 내 문의 지우기
         * @description 답변 대기만 지운다(답변 완료면 B001). 없거나 남의 문의면 R001
         */
        delete: operations["delete_10"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/inquiries/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 문의 목록
         * @description 쓴 최신순 페이징
         */
        get: operations["getMyPage"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 길드
         * @description 속한 길드, 대기 신청, 받은 초대. 관리자 계정은 A604
         */
        get: operations["me_3"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/faqs": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * FAQ 목록
         * @description 켜져 있고 분류가 사용 중인 FAQ만, 순서대로 답까지 준다. keyword는 질문이나 답에 들어 있는 글자
         */
        get: operations["list_3"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/faqs/categories": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 고객센터 분류
         * @description 지금 고를 수 있는 분류만 코드 관리의 순서대로 준다. FAQ의 분류 단추와 문의·FAQ 쓰기의 분류 고르기에 쓴다. 공통코드 화면용 목록은 로그인이 필요해 로그인하지 않은 FAQ 화면을 위해 따로 둔다
         */
        get: operations["categories"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/codes/{groupCode}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 그룹의 코드 목록
         * @description 선택 상자 등에 쓴다. includeDisabled=true면 사용 안 함 코드도 enabled=false로 준다 (예전 데이터의 코드 이름을 보일 때). 그룹이 없으면 R001. moa: 그룹이 꺼져 있으면 빈 목록이다 (includeDisabled=true면 그대로 준다, specs/004-admin-codes FR-008)
         */
        get: operations["getCodes_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/support-contact": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 운영 이메일
         * @description 관리자가 삭제한 계정 안내에 보인다. 설정이 없으면 email이 null
         */
        get: operations["get_10"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/sign-up/availability": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 이메일 가입을 쓸 수 있는지
         * @description 메일이 꺼진 환경(app.mail.sender = off)이면 false (FR-018)
         */
        get: operations["availability"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/{provider}/callback": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 콜백
         * @description 제공자가 돌려보내는 주소. 결과에 따라 /auth/oauth/done, /sign-up/nickname, /sign-in?oauthError=… 로 보낸다
         */
        get: operations["callback"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/{provider}/authorize": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 인가 시작
         * @description 브라우저가 이 주소로 이동한다. oauth_state 쿠키를 심고 제공자 인가 화면으로 보낸다. 제공자 설정이 없으면 /sign-in?oauthError=disabled로 보낸다
         */
        get: operations["authorize"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/oauth/providers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 제공자 목록
         * @description 설정이 있는 제공자만 준다. 로그인 화면은 이 목록의 단추만 보인다 (US3-AC3)
         */
        get: operations["providers"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/suspensions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 정지 이력
         * @description moa 021: 최근 것부터. 끝난 방법 RELEASED·REPLACED·EXPIRED, 지금 걸린 정지는 end가 null
         */
        get: operations["history"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/users/{id}/login-failure": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 로그인 실패 잠금 상태
         * @description moa 019 (specs/019-basic-signup FR-026): 로그인 실패로 잠겼으면 풀리는 시각, 아니면(기록 없음·안 잠김·시각 지남) lockedUntil null. 없으면 R001
         */
        get: operations["loginFailure"];
        put?: never;
        post?: never;
        /**
         * 로그인 실패 잠금 풀기
         * @description moa 019 (specs/019-basic-signup FR-026): 그 계정 아이디의 로그인 실패 기록을 지우고 작업 이력을 남긴다. 잠기지 않음 B509, 다룰 수 없는 계정(최고 관리자 계정, 나보다 권한이 많은 관리자 계정) A005, 최고 관리자 계정 B001
         */
        delete: operations["releaseLoginFailure"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/screens": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 연결 화면 목록
         * @description 메뉴에 걸 수 있는 화면. 관리 연결 화면 먼저, 그 안에서는 등록 순서
         */
        get: operations["getScreens"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/roles/permission-tree": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 권한 트리
         * @description moa: 역할 창에서 권한을 고르는 관리 메뉴 트리(꺼진 메뉴 포함)와 메뉴에 없는 관리 연결 화면 (specs/003-admin-roles FR-004)
         */
        get: operations["getPermissionTree"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/purge-logs": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 파기 이력 목록
         * @description 최신순. 조건(target, from, to)은 모두 선택이고 함께 주면 AND. from이 to보다 늦으면 V001
         */
        get: operations["getPage_6"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/purge-logs/export": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 파기 이력 내려받기
         * @description 조건에 맞는 결과 전부를 화면과 같은 칸·순서로. 엑셀 10,000줄·PDF 2,000줄을 넘으면 B801(파일·기록 없음). 받으면 작업 이력에 이력 내려받기가 남는다. 파일 이름은 Content-Disposition
         */
        get: operations["exportPurgeLogs"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/permissions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 권한 목록
         * @description 코드에 등록된 권한 전부. 역할에 묶을 수 있는 것이다
         */
        get: operations["getPermissions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/login-histories": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 접속 이력 목록
         * @description 최신순. 조건(userId, loginId, success, from, to)은 모두 선택이고 함께 주면 AND. from이 to보다 늦으면 V001
         */
        get: operations["getPage_7"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/login-histories/export": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 접속 이력 내려받기
         * @description 조건에 맞는 결과 전부를 화면과 같은 칸·순서로. 엑셀 10,000줄·PDF 2,000줄을 넘으면 B801(파일·기록 없음). 받으면 작업 이력에 이력 내려받기가 남는다. 파일 이름은 Content-Disposition
         */
        get: operations["exportLoginHistories"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/inquiries": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 문의 목록
         * @description 쓴 최신순 페이징. 상태를 보내지 않으면 답변 대기만
         */
        get: operations["search_7"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/inquiries/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 문의 하나
         * @description 없으면 R001
         */
        get: operations["get_11"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/forbidden-words/download": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 금칙어 내려받기
         * @description 조건에 맞는 키워드를 바꾼 시각 최신 순으로 한 줄에 하나씩 쓴 UTF-8 txt. 종류·처리 방식은 넣지 않는다
         */
        get: operations["download"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/code-groups/tree": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * moa: 공통코드 트리
         * @description 그룹마다(그룹 순서, 같으면 만든 순서) 항목(사용 안 함 포함, 정렬 순서대로)
         */
        get: operations["getTree"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/action-histories": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 작업 이력 목록
         * @description 최신순. 조건(from, to, actionType, actorLoginId, targetLoginId, targetUserId)은 모두 선택이고 함께 주면 AND. 아이디는 작업 때 값과 정확히 같은 것을 찾는다. from이 to보다 늦으면 V001
         */
        get: operations["getPage_8"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/admin/action-histories/export": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 작업 이력 내려받기
         * @description 조건에 맞는 결과 전부를 화면과 같은 칸·순서로. 엑셀 10,000줄·PDF 2,000줄을 넘으면 B801(파일·기록 없음). 받으면 작업 이력에 이력 내려받기가 남는다. 파일 이름은 Content-Disposition
         */
        get: operations["exportActionHistories"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/users/me/social-accounts/{provider}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 연결 해제
         * @description 비밀번호가 없고 남은 연결이 이것 하나면 A013. 연결이 없으면 그대로 204. 파기 이력·접속 이력은 남기지 않는다
         */
        delete: operations["disconnect"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/members/{userId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 멤버 내보내기
         * @description 방장만(A101). 그 회원은 이 파티에 다시 들어오지 못한다. 멤버가 아니면 R001, 자기 자신이면 B113
         */
        delete: operations["kick"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/members/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 파티 나가기
         * @description 방장이면 가장 먼저 들어온 멤버가 잇고, 마지막이면 해산한다. 멤버가 아니면 A102
         */
        delete: operations["leave"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/parties/{id}/join-requests/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 내 신청 취소
         * @description 대기 중인 내 신청이 없으면 R001
         */
        delete: operations["cancel"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/members/{userId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 내보내기
         * @description 길드장·운영진만(A602). 운영진이 운영진·길드장을 내보내면 A605, 자기 자신 B616
         */
        delete: operations["kick_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/members/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 나가기
         * @description 길드원이 아니면 A603. 다른 길드원이 있는 길드장은 B611. 혼자 남은 길드장이 나가면 해산한다
         */
        delete: operations["leave_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/guilds/{id}/join-requests/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 내 신청 취소
         * @description 대기 신청이 없으면 R001
         */
        delete: operations["cancel_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/auth/sign-up/ticket": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 가입 인증 버리기
         * @description email_signup 쿠키를 지운다. 아이디·비밀번호 더하기 화면의 "내 계정이 아니에요"가 부른다. 계정은 바꾸지 않는다 (FR-025)
         */
        delete: operations["discardTicket"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        /** @description 프로필 저장 요청. 모든 칸을 보낸다. null이나 빈 배열은 비움 */
        ProfileSaveRequest: {
            /**
             * @description 기본 아바타 키 (GET /api/v1/profile/avatars). null이면 default
             * @example cat
             */
            avatar?: string;
            /** @description 자기소개. 500자까지 */
            bio?: string;
            /**
             * Format: int32
             * @description 출생 연도. 1900~올해
             * @example 2000
             */
            birthYear?: number;
            /**
             * @description 성별: MALE, FEMALE, UNDISCLOSED
             * @example FEMALE
             */
            gender?: string;
            /** @description 나이·성별 공개. null이면 거짓 */
            ageGenderPublic?: boolean;
            /**
             * @description 디스코드 사용자 이름. 2~32자 영문 소문자·숫자·_·.
             * @example moa_user.01
             */
            discordTag?: string;
            /**
             * @description 디스코드 공개 범위: PRIVATE, FRIENDS, MEMBERS. null이면 PRIVATE
             * @example MEMBERS
             */
            discordVisibility?: string;
            /** @description 플레이 시간대 (PLAY_TIME 코드) */
            playTimes?: string[];
        };
        /** @description 플레이 가능 시간대 */
        PlayTime: {
            /**
             * @description 코드
             * @example WEEKDAY_EVENING
             */
            code: string;
            /**
             * @description 이름
             * @example 평일 저녁
             */
            name: string;
        };
        /** @description 내 프로필 */
        ProfileGetResponse: {
            /**
             * @description 닉네임 (tb_user.name)
             * @example 모아
             */
            nickname: string;
            /**
             * @description 닉네임 태그. 프로필이 아직 없으면 null
             * @example 0421
             */
            nicknameTag?: string;
            /**
             * @description 아바타 키. 목록에서 빠진 키면 default
             * @example default
             */
            avatar: string;
            /** @description 자기소개 */
            bio?: string;
            /**
             * Format: int32
             * @description 출생 연도
             * @example 2000
             */
            birthYear?: number;
            /**
             * Format: int32
             * @description 나이 (올해 − 출생 연도). 출생 연도가 없으면 null
             * @example 26
             */
            age?: number;
            /**
             * @description 성별
             * @enum {string}
             */
            gender?: "MALE" | "FEMALE" | "UNDISCLOSED";
            /** @description 나이·성별 공개 */
            ageGenderPublic: boolean;
            /** @description 디스코드 사용자 이름 */
            discordTag?: string;
            /**
             * @description 디스코드 공개 범위
             * @enum {string}
             */
            discordVisibility: "PRIVATE" | "FRIENDS" | "MEMBERS";
            /** @description 플레이 가능 시간대 (공통코드 순서, 꺼진 값도 이름과 함께) */
            playTimes: components["schemas"]["PlayTime"][];
            /**
             * Format: date-time
             * @description 다음에 닉네임을 바꿀 수 있는 시각. 지금 바꿀 수 있으면 null
             */
            nicknameChangeableAt?: string;
        };
        /** @description 내 비밀번호 바꾸기 요청 */
        PasswordChangeRequest: {
            /** @description 지금 비밀번호 (임시 비밀번호 포함) */
            currentPassword: string;
            /** @description 새 비밀번호. 8~100자 */
            newPassword: string;
        };
        /** @description 닉네임 바꾸기 요청 */
        NicknameChangeRequest: {
            /**
             * @description 새 닉네임. 2~12자 한글·영문·숫자·_
             * @example 모아
             */
            nickname: string;
        };
        /** @description 닉네임 바꾸기 결과 */
        NicknameChangeResponse: {
            /**
             * @description 닉네임
             * @example 모아
             */
            nickname: string;
            /**
             * @description 닉네임 태그
             * @example 0421
             */
            nicknameTag?: string;
            /**
             * Format: date-time
             * @description 다음에 닉네임을 바꿀 수 있는 시각. 지금 바꿀 수 있으면 null
             */
            nicknameChangeableAt?: string;
        };
        /** @description 숏폼 설명·게임·포지션 고치기 */
        ShortformRequest: {
            /** @description 게임 코드 (GAME 그룹) */
            gameCode: string;
            /** @description 포지션 코드 (<게임>_POSITION 그룹). 없으면 비운다 */
            positionCode: string;
            /** @description 설명 (0~150자) */
            description: string;
        };
        /** @description 숏폼 */
        ShortformResponse: {
            /**
             * Format: int64
             * @description 숏폼 ID
             */
            id: number;
            /** @description 올린 회원 */
            uploader: components["schemas"]["ShortformUploaderResponse"];
            /** @description 게임 코드 */
            gameCode: string;
            /** @description 포지션 코드. 없으면 null */
            positionCode: string;
            /** @description 설명 */
            description: string;
            /**
             * @description 상태 (PROCESSING, READY, FAILED). 다른 사람에게는 READY만 보인다
             * @enum {string}
             */
            status: "PROCESSING" | "READY" | "FAILED";
            /**
             * Format: int32
             * @description 원본 너비 (회전 반영)
             */
            width: number;
            /**
             * Format: int32
             * @description 원본 높이 (회전 반영)
             */
            height: number;
            /**
             * Format: int32
             * @description 길이 (ms)
             */
            durationMs: number;
            /** @description 소리 트랙이 있는지 */
            hasAudio: boolean;
            /** @description hd 화질이 있는지 */
            hasHd: boolean;
            /**
             * Format: int32
             * @description 좋아요 수
             */
            likeCount: number;
            /**
             * Format: int32
             * @description 조회수
             */
            viewCount: number;
            /** @description 내가 좋아요를 눌렀는지. 로그인하지 않았으면 false */
            liked: boolean;
            /** @description 내가 올렸는지 */
            mine: boolean;
            /**
             * Format: date-time
             * @description 올린 시각
             */
            createdAt: string;
        };
        /** @description 숏폼을 올린 회원 */
        ShortformUploaderResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 표시 이름. 탈퇴했으면 "탈퇴한 회원" */
            displayName: string;
            /** @description 기본 아바타 키 */
            avatarKey: string;
        };
        /** @description 좋아요 상태 */
        ShortformLikeResponse: {
            /** @description 내가 눌렀는지 */
            liked: boolean;
            /**
             * Format: int32
             * @description 좋아요 수
             */
            likeCount: number;
        };
        /** @description 파티 정보 고치기 (specs/008-party US7-AC1, US10-AC10). 모든 칸을 보낸 값으로 바꾼다 */
        PartyModifyRequest: {
            /**
             * @description 게임 코드 (GAME)
             * @example LOL
             */
            gameCode: string;
            /** @description 모드 코드 (<게임>_MODE) */
            modeCode: string;
            /** @description 최소 티어 코드 (<게임>_TIER) */
            tierMinCode: string;
            /** @description 최대 티어 코드 (<게임>_TIER) */
            tierMaxCode: string;
            /** @description 제목 1~50자 */
            title: string;
            /** @description 소개 0~1000자 */
            description: string;
            /**
             * Format: int32
             * @description 모집 인원 (방장 포함) 2~10. 포지션 조건이 있으면 쓰지 않고 자리의 합으로 정한다
             */
            capacity: number;
            /** @description 모집할 포지션. 비우면 포지션 조건이 없다 */
            positions: components["schemas"]["PartyPositionRequest"][];
            /** @description 방장 포지션. 포지션 조건이 있으면 필요하다 */
            hostPositionCode: string;
        };
        /** @description 모집할 포지션과 자리 수 */
        PartyPositionRequest: {
            /**
             * @description 포지션 코드 (<게임>_POSITION)
             * @example JUNGLE
             */
            positionCode: string;
            /**
             * Format: int32
             * @description 자리 수. 롤은 늘 1
             * @example 1
             */
            slots: number;
        };
        /** @description 파티 상세 */
        PartyDetailResponse: {
            /**
             * Format: int64
             * @description 파티 ID
             */
            id: number;
            /** @description 게임 코드 */
            gameCode: string;
            /** @description 모드 코드 */
            modeCode: string;
            /** @description 제목 */
            title: string;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "PRIVATE";
            /**
             * Format: int32
             * @description 현재 인원
             */
            memberCount: number;
            /**
             * Format: int32
             * @description 모집 인원 (방장 포함)
             */
            capacity: number;
            /** @description 빈 포지션 */
            openPositions: components["schemas"]["PartyOpenPositionResponse"][];
            /** @description 최소 티어 코드 */
            tierMinCode: string;
            /** @description 최대 티어 코드 */
            tierMaxCode: string;
            /** @description 방장 */
            host: components["schemas"]["PartyUserResponse"];
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
            /** @description 소개 */
            description: string;
            /**
             * @description 모집 상태
             * @enum {string}
             */
            status: "RECRUITING" | "CLOSED";
            /** @description 방장이 직접 마감했는지 */
            closedByHost: boolean;
            /** @description 포지션 조건을 걸었는지 */
            positionEnabled: boolean;
            /** @description 포지션 자리와 차지한 수 */
            positions: components["schemas"]["PartyPositionResponse"][];
            /** @description 멤버. 들어온 순서 */
            members: components["schemas"]["PartyMemberResponse"][];
            /** @description 보는 회원과의 관계 */
            me: components["schemas"]["PartyMeResponse"];
            /** @description 초대 링크. 방장에게만 있다 */
            invite: components["schemas"]["PartyInviteResponse"];
        };
        /** @description 초대 링크 (specs/008-party US4-AC1). 방장에게만 보인다 */
        PartyInviteResponse: {
            /**
             * @description 초대 코드 8자
             * @example K7Q2M9XA
             */
            code: string;
            /**
             * @description 초대 링크 (화면 경로). 앞의 주소는 화면이 붙인다
             * @example /invite/K7Q2M9XA
             */
            url: string;
        };
        /** @description 보는 회원과 파티의 관계 */
        PartyMeResponse: {
            /**
             * @description 관계. 로그인하지 않았으면 NONE
             * @enum {string}
             */
            relation: "NONE" | "MEMBER" | "HOST" | "PENDING" | "BANNED";
            /**
             * Format: int64
             * @description 내 대기 신청 ID. relation이 PENDING일 때만
             */
            joinRequestId: number;
        };
        /** @description 파티 멤버 */
        PartyMemberResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 표시 이름 (닉네임) */
            displayName: string;
            /**
             * @description 역할
             * @enum {string}
             */
            role: "HOST" | "MEMBER";
            /** @description 차지한 포지션. 포지션 조건이 없으면 null */
            positionCode: string;
            /** @description 본인이 적은 티어 (선택) */
            tierCode: string;
            /**
             * Format: date-time
             * @description 들어온 시각
             */
            joinedAt: string;
        };
        /** @description 빈자리가 남은 포지션 */
        PartyOpenPositionResponse: {
            /** @description 포지션 코드 */
            positionCode: string;
            /**
             * Format: int32
             * @description 남은 자리 수
             */
            remaining: number;
        };
        /** @description 포지션 자리와 차지한 수 */
        PartyPositionResponse: {
            /** @description 포지션 코드 */
            positionCode: string;
            /**
             * Format: int32
             * @description 자리 수 (방장 자리 포함)
             */
            slots: number;
            /**
             * Format: int32
             * @description 그 포지션의 멤버 수
             */
            filled: number;
        };
        /** @description 파티 회원 */
        PartyUserResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 표시 이름 (닉네임). 탈퇴한 회원은 "탈퇴한 회원" */
            displayName: string;
        };
        /** @description 참가 방식 바꾸기 (specs/008-party US7-AC2~AC4) */
        PartyJoinPolicyRequest: {
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "PRIVATE";
        };
        /** @description 길드 만들기·고치기 (specs/024-guild FR-001) */
        GuildRequest: {
            /** @description 이름 2~20자. 앞뒤 공백을 빼고 대소문자 없이 겹치지 않아야 한다 */
            name: string;
            /** @description 소개 0~500자 */
            description: string;
            /** @description 주 게임 코드 (GAME 그룹). 없으면 비운다 */
            gameCode: string;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "INVITE_ONLY";
        };
        /** @description 길드 채널 */
        GuildChannelResponse: {
            /**
             * Format: int64
             * @description 채널 ID
             */
            id: number;
            /** @description 이름 */
            name: string;
        };
        /** @description 길드 상세 */
        GuildDetailResponse: {
            /**
             * Format: int64
             * @description 길드 ID
             */
            id: number;
            /** @description 이름 */
            name: string;
            /** @description 소개 */
            description: string;
            /** @description 주 게임 코드. 없으면 null */
            gameCode: string;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "INVITE_ONLY";
            /**
             * Format: int32
             * @description 길드원 수
             */
            memberCount: number;
            /**
             * Format: int32
             * @description 길드원 상한
             */
            capacity: number;
            /** @description 길드장 */
            owner: components["schemas"]["GuildUserResponse"];
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
            /** @description 길드원. 길드장, 운영진, 길드원 순, 같은 역할은 들어온 순 */
            members: components["schemas"]["GuildMemberResponse"][];
            /** @description 채널. 길드원에게만, 아니면 빈 목록 */
            channels: components["schemas"]["GuildChannelResponse"][];
            /** @description 나와의 관계 */
            me: components["schemas"]["GuildMeResponse"];
            /**
             * Format: int32
             * @description 대기 신청 수. 길드장·운영진에게만, 아니면 null
             */
            pendingRequestCount: number;
        };
        /** @description 보는 사람과 길드의 관계 */
        GuildMeResponse: {
            /**
             * @description 관계
             * @enum {string}
             */
            relation: "NONE" | "MEMBER" | "MANAGER" | "OWNER" | "PENDING" | "BANNED";
            /**
             * Format: int64
             * @description 대기 신청 ID. PENDING일 때만
             */
            joinRequestId: number;
        };
        /** @description 길드원 */
        GuildMemberResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 표시 이름 (닉네임) */
            displayName: string;
            /**
             * @description 역할
             * @enum {string}
             */
            role: "OWNER" | "MANAGER" | "MEMBER";
            /**
             * Format: date-time
             * @description 들어온 시각
             */
            joinedAt: string;
        };
        /** @description 길드 회원 */
        GuildUserResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 표시 이름 (닉네임). 탈퇴한 회원은 "탈퇴한 회원" */
            displayName: string;
        };
        /** @description 길드원 역할 바꾸기 (specs/024-guild US5-AC3) */
        GuildRoleRequest: {
            /**
             * @description MANAGER 또는 MEMBER. 길드장은 넘기기로 바꾼다
             * @enum {string}
             */
            role: "OWNER" | "MANAGER" | "MEMBER";
        };
        /** @description 채널 만들기·이름 바꾸기 (specs/024-guild FR-013) */
        GuildChannelRequest: {
            /** @description 이름 1~20자 */
            name: string;
        };
        /** @description 사용자 역할 바꾸기 요청 */
        UserRoleReplaceRequest: {
            /**
             * @description 줄 역할 ID 전부. 빈 목록이면 모두 뺀다
             * @example [
             *       1,
             *       2
             *     ]
             */
            roleIds: number[];
        };
        /** @description 사용자 정보 바꾸기 요청 */
        UserRenameRequest: {
            /**
             * @description 이름
             * @example 홍길동
             */
            name: string;
        };
        /** @description 역할 */
        AccessRoleRef: {
            /**
             * Format: int64
             * @description 역할 ID
             */
            id: number;
            /**
             * @description 이름
             * @example 보안 담당
             */
            name: string;
        };
        /** @description moa 021: 지금 걸린 정지 */
        SuspensionRef: {
            /**
             * @description 정지 종류
             * @enum {string}
             */
            type: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * Format: date-time
             * @description 끝 시각. 영구면 null
             */
            endsAt?: string;
        };
        /** @description 사용자 (관리) */
        UserAdminResponse: {
            /**
             * Format: int64
             * @description 사용자 ID
             */
            id: number;
            /**
             * @description 로그인 아이디
             * @example hong
             */
            loginId: string;
            /**
             * @description 이름
             * @example 홍길동
             */
            name: string;
            /**
             * @description 계정 종류 (moa: USER 회원, ADMIN 관리자 계정)
             * @example USER
             * @enum {string}
             */
            role: "USER" | "ADMIN";
            /** @description 잠김 여부 */
            locked: boolean;
            /**
             * Format: date-time
             * @description 잠근 시각 (시간대 포함). 잠기지 않았으면 없다
             */
            lockedAt?: string;
            /** @description 임시 비밀번호를 받아 아직 바꾸지 않았다 */
            passwordChangeRequired: boolean;
            /** @description 비밀번호로 로그인하는 계정인지. false(소셜)면 비밀번호 초기화를 할 수 없다 */
            hasPassword: boolean;
            /**
             * Format: date-time
             * @description 만든 시각 (시간대 포함)
             */
            createdAt: string;
            /** @description moa: 받은 역할 (specs/002-admin-users FR-006). 목록·하나 조회에서만 채우고 바꾸기 응답에서는 비어 있다. 회원은 비어 있다 */
            accessRoles: components["schemas"]["AccessRoleRef"][];
            /** @description moa: 최고 관리자 역할을 가졌나. 목록·하나 조회에서만 채운다 */
            superAdmin: boolean;
            /**
             * @description moa: 요청한 사람이 이 계정을 다룰 수 없는 이유 (research R10). 다룰 수 있으면 null. 목록·하나 조회에서만 채운다
             * @enum {string}
             */
            protection?: "FIXED" | "SUPER_ADMIN_ONLY" | "WIDER_PERMISSIONS";
            /** @description moa: 연결된 소셜 제공자 (specs/002-admin-users FR-004). 없으면 빈 목록. 목록·하나 조회에서만 채우고 바꾸기 응답에서는 비어 있다 */
            socialProviders: ("GOOGLE" | "NAVER")[];
            /**
             * Format: date-time
             * @description moa 018: 관리자가 지운 시각. 지우지 않았으면 없다
             */
            deletedAt?: string;
            /** @description moa 018: 관리자 삭제 사유. 지우지 않았으면 없다 */
            deletedReason?: string;
            /**
             * Format: date-time
             * @description moa 018: 완전 삭제 예정 시각 (지운 때 + 30일, US6: 탈퇴 예정은 탈퇴한 때 + 30일). 지우지 않았거나 지운 관리자 계정이면 없다
             */
            purgeAt?: string;
            /** @description moa 018: 관리자가 복구할 수 있는지 (회원, 지운 지 30일 안. US6: 탈퇴 예정은 탈퇴한 지 30일 안) */
            restorable: boolean;
            /**
             * @description moa 018: 알림 메일을 보낼 곳 (MEMBER_EMAIL·SOCIAL_EMAIL·NONE). 하나 조회에서만 채운다. 주소 원문은 없다
             * @enum {string|null}
             */
            noticeChannel?: "MEMBER_EMAIL" | "SOCIAL_EMAIL" | "NONE" | null;
            /** @description moa 021: 지금 걸린 정지 (종류·끝 시각). 정지 중이 아니면 null. 목록·하나 조회에서만 채운다 */
            suspension?: components["schemas"]["SuspensionRef"];
            /**
             * @description moa 018 US6: 파기 예정 계정의 상태 (WITHDRAWAL 탈퇴 예정, DELETION 삭제 예정, DELETED_NOT_PURGED 지운 관리자 계정·파기 안 함). 탈퇴도 삭제도 아니면 null
             * @enum {string|null}
             */
            pendingStatus?: "WITHDRAWAL" | "DELETION" | "DELETED_NOT_PURGED" | null;
            /**
             * Format: date-time
             * @description moa 018 US6: 요청 시각 (탈퇴한 때, 없으면 지운 때). 둘 다 없으면 없다
             */
            requestedAt?: string;
            /**
             * Format: date-time
             * @description moa 018 US6: 스스로 탈퇴한 시각. 탈퇴하지 않았으면 없다
             */
            withdrawnAt?: string;
        };
        /** @description 시스템 역할 바꾸기 요청 */
        UserRoleChangeRequest: {
            /**
             * @description 시스템 역할
             * @example ADMIN
             * @enum {string}
             */
            role: "USER" | "ADMIN";
        };
        /** @description 역할 바꾸기 요청. 코드는 바꾸지 않는다 */
        RoleModifyRequest: {
            /**
             * @description 이름
             * @example 운영 매니저
             */
            name: string;
            /** @description 설명 */
            description?: string;
            /**
             * @description 묶을 권한 키 (통째로 바꾼다)
             * @example [
             *       "CODE_MANAGE"
             *     ]
             */
            permissions: string[];
        };
        /** @description 역할 */
        RoleResponse: {
            /**
             * Format: int64
             * @description 역할 ID
             */
            id: number;
            /**
             * @description 역할 코드
             * @example MANAGER
             */
            code: string;
            /**
             * @description 이름
             * @example 운영 매니저
             */
            name: string;
            /** @description 설명 */
            description?: string;
            /**
             * @description 묶은 권한 키 (이름순). 최고 관리자 역할은 비고 모든 권한을 갖는다
             * @example [
             *       "CODE_MANAGE"
             *     ]
             */
            permissions: string[];
            /**
             * Format: int64
             * @description 이 역할을 가진 사용자 수
             * @example 3
             */
            userCount: number;
            /** @description moa: 코드에 고정된 최고 관리자 역할인가. 바꾸거나 지울 수 없다 (specs/003-admin-roles FR-010) */
            fixed: boolean;
            /**
             * @description moa: 묶은 권한의 이름 (사용자 관리 드로어에 작게 보인다)
             * @example [
             *       "코드 관리"
             *     ]
             */
            permissionNames: string[];
            /** @description moa: 요청한 사람이 이 역할을 다루고 주고 뺄 수 있나 */
            grantable: boolean;
            /**
             * @description moa: 다룰 수 없는 이유. 다룰 수 있으면 null
             * @enum {string}
             */
            blockReason?: "FIXED" | "SUPER_ADMIN_ONLY" | "WIDER_PERMISSIONS";
        };
        /** @description 팝업 등록·고치기 (specs/016-banner-popup FR-004) */
        PopupSaveRequest: {
            /**
             * @description 제목
             * @example 12월 시즌 대회 열려요
             */
            title: string;
            /** @description 내용 HTML. 허용한 서식만 남기고 걸러 저장한다 (rich-text) */
            content: string;
            /**
             * @description 연결 주소. /로 시작하는 내부 주소나 http·https 주소
             * @example /notices/42
             */
            linkUrl?: string;
            /**
             * Format: date-time
             * @description 노출 시작 일시
             * @example 2026-12-01T10:00:00+09:00
             */
            startsAt: string;
            /**
             * Format: date-time
             * @description 노출 끝 일시. 비면 끌 때까지. 있으면 시작보다 뒤
             * @example 2026-12-10T23:59:00+09:00
             */
            endsAt?: string;
            /**
             * Format: int32
             * @description 순서 (작을수록 먼저)
             * @example 0
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
        };
        /** @description 팝업 (관리) */
        PopupAdminResponse: {
            /**
             * Format: int64
             * @description 팝업 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /** @description 내용 HTML (저장 때 걸렀다) */
            content: string;
            /** @description 연결 주소 */
            linkUrl?: string;
            /**
             * Format: date-time
             * @description 노출 시작 일시
             */
            startsAt: string;
            /**
             * Format: date-time
             * @description 노출 끝 일시. 없으면 끌 때까지
             */
            endsAt?: string;
            /**
             * Format: int32
             * @description 순서
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "SCHEDULED" | "ACTIVE" | "ENDED" | "DISABLED";
            /**
             * Format: date-time
             * @description 등록한 시각
             */
            createdAt: string;
            /**
             * Format: date-time
             * @description 고친 시각
             */
            updatedAt: string;
        };
        /** @description 여러 팝업 켜기·끄기 */
        PopupEnabledRequest: {
            /**
             * @description 팝업 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
            /** @description 켜짐 */
            enabled: boolean;
        };
        /** @description 공지 고치기. 상태와 게시 시각은 그대로다 */
        NoticeModifyRequest: {
            /**
             * @description 제목
             * @example 점검 안내
             */
            title: string;
            /** @description 본문 HTML. 허용한 서식만 남기고 걸러 저장한다 (rich-text) */
            content: string;
        };
        /** @description 공지 (관리) */
        NoticeAdminResponse: {
            /**
             * Format: int64
             * @description 공지 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /** @description 본문 HTML (저장 때 걸렀다) */
            content: string;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "DRAFT" | "PUBLISHED";
            /** @description 상단 고정 */
            pinned: boolean;
            /**
             * Format: date-time
             * @description 게시 시각. 임시 저장이면 없다
             */
            publishedAt?: string;
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
            /**
             * Format: date-time
             * @description 고친 시각
             */
            updatedAt: string;
        };
        /** @description 공지 고정·풀기 */
        NoticePinRequest: {
            /** @description 상단 고정 */
            pinned: boolean;
        };
        /** @description 메뉴 바꾸기 요청 */
        MenuModifyRequest: {
            /**
             * Format: int64
             * @description 부모 메뉴 ID. 없으면 1단계
             */
            parentId?: number;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /**
             * @description moa: 가리키는 연결 화면 키 (GET /api/v1/admin/screens). 비우면 묶음 메뉴(1단계만). 등록되지 않았거나 대상이 다르면 V001
             * @example ADMIN_CODES
             */
            screenKey?: string;
            /**
             * @description 아이콘 이름
             * @example list
             */
            icon?: string;
            /**
             * Format: int32
             * @description 정렬 순서
             * @example 10
             */
            sortOrder: number;
            /** @description 사용 여부. false면 내 메뉴에서 빠진다 */
            enabled: boolean;
            /**
             * @description moa: 메뉴 대상 (ADMIN 관리 셸, USER 사용자 셸). 비우면 그대로 둔다. 1단계 메뉴를 바꾸면 하위 메뉴도 바뀌고, 하위 메뉴는 부모를 따른다
             * @example ADMIN
             * @enum {string}
             */
            audience?: "ADMIN" | "USER";
            /**
             * @description moa: 사용자 화면 메뉴의 공개 범위 (PUBLIC 모두, MEMBER 로그인한 사용자). 사용자 화면 메뉴는 필수, 로그인이 필요한 연결 화면은 MEMBER만(V001). 관리 메뉴·묶음 메뉴는 버린다
             * @example PUBLIC
             * @enum {string}
             */
            visibility?: "PUBLIC" | "MEMBER";
        };
        /** @description 메뉴가 가리키는 연결 화면 */
        MenuScreen: {
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /**
             * @description 화면 경로
             * @example /admin/codes
             */
            path: string;
            /**
             * @description 관리 연결 화면의 권한 키. 사용자 연결 화면은 없다
             * @example CODE_MANAGE
             */
            permission?: string;
            /**
             * @description 관리 연결 화면의 권한 이름
             * @example 공통코드 관리
             */
            permissionName?: string;
            /** @description 로그인이 필요한가. 관리 연결 화면은 언제나 true */
            signInRequired: boolean;
        };
        /** @description 메뉴 (관리) */
        MenuTreeResponse: {
            /**
             * Format: int64
             * @description 메뉴 ID
             */
            id: number;
            /**
             * Format: int64
             * @description 부모 메뉴 ID. 1단계면 없다
             */
            parentId?: number;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /**
             * @description 아이콘 이름
             * @example list
             */
            icon?: string;
            /**
             * Format: int32
             * @description 정렬 순서
             * @example 10
             */
            sortOrder: number;
            /** @description 사용 여부 */
            enabled: boolean;
            /**
             * @description moa: 메뉴 대상 (ADMIN 관리 셸, USER 사용자 셸)
             * @example ADMIN
             * @enum {string}
             */
            audience: "ADMIN" | "USER";
            /**
             * @description moa: 가리키는 연결 화면 키. 묶음 메뉴면 없다
             * @example ADMIN_CODES
             */
            screenKey?: string;
            /** @description moa: 가리키는 연결 화면. 묶음 메뉴이거나 없는 연결 화면이면 없다 */
            screen?: components["schemas"]["MenuScreen"];
            /** @description moa: 연결 화면 키가 있는데 등록된 연결 화면이 없다 (코드에서 빠졌다). 사이드바에 보이지 않는다 */
            missingScreen: boolean;
            /**
             * @description moa: 사용자 화면 메뉴의 공개 범위. 관리 메뉴·묶음 메뉴는 없다
             * @example PUBLIC
             * @enum {string}
             */
            visibility?: "PUBLIC" | "MEMBER";
            /** @description 하위 메뉴 */
            children: components["schemas"]["MenuTreeResponse"][];
        };
        /** @description 순서 바꾸기 한 줄 */
        MenuOrderRequest: {
            /**
             * Format: int64
             * @description 메뉴 ID
             */
            id: number;
            /**
             * Format: int64
             * @description 부모 메뉴 ID. 없으면 1단계
             */
            parentId?: number;
            /**
             * Format: int32
             * @description 정렬 순서
             * @example 10
             */
            sortOrder: number;
        };
        /** @description moa: 여러 메뉴의 사용 여부 한꺼번에 바꾸기 요청 */
        MenuEnabledRequest: {
            /**
             * @description 메뉴 ID들
             * @example [
             *       3,
             *       4
             *     ]
             */
            ids: number[];
            /** @description 사용 여부 */
            enabled: boolean;
        };
        /** @description 문의 답변 쓰기·고치기 (specs/017-customer-center FR-008) */
        InquiryAnswerRequest: {
            /** @description 답변 HTML. 허용한 서식만 남기고 걸러 저장한다 (rich-text) */
            content: string;
        };
        /** @description 금칙어 추가·수정 */
        ForbiddenWordSaveRequest: {
            /** @description 키워드 (앞뒤 공백은 지운다, 30자까지) */
            keyword?: string;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "PROFANITY" | "RESERVED" | "EXCEPTION";
            /**
             * @description 처리 방식. 욕설은 필수, 예약어는 BLOCK만, 예외 단어는 비운다
             * @enum {string}
             */
            action?: "BLOCK" | "MASK";
        };
        /** @description 금칙어 */
        ForbiddenWordResponse: {
            /**
             * Format: int64
             * @description 금칙어 ID
             */
            id: number;
            /** @description 키워드 */
            keyword: string;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "PROFANITY" | "RESERVED" | "EXCEPTION";
            /**
             * @description 처리 방식 (예외 단어는 null)
             * @enum {string}
             */
            action?: "BLOCK" | "MASK";
            /**
             * Format: date-time
             * @description 바꾼 시각 (시간대 포함)
             */
            updatedAt: string;
        };
        /** @description FAQ 등록·고치기 (specs/017-customer-center FR-004) */
        FaqSaveRequest: {
            /**
             * @description 분류 (SUPPORT_CATEGORY 항목 코드)
             * @example ACCOUNT
             */
            categoryCode: string;
            /**
             * @description 질문
             * @example 비밀번호를 잊었어요
             */
            question: string;
            /** @description 답 HTML. 허용한 서식만 남기고 걸러 저장한다 (rich-text) */
            answer: string;
            /**
             * Format: int32
             * @description 순서 (작을수록 먼저)
             * @example 0
             */
            sortOrder: number;
            /** @description 켜짐 (사용자에게 보임) */
            enabled: boolean;
        };
        /** @description FAQ (관리) */
        FaqAdminResponse: {
            /**
             * Format: int64
             * @description FAQ ID
             */
            id: number;
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 */
            categoryName: string;
            /** @description 질문 */
            question: string;
            /** @description 답 HTML (저장 때 걸렀다) */
            answer: string;
            /**
             * Format: int32
             * @description 순서
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
            /**
             * Format: date-time
             * @description 등록한 시각
             */
            createdAt: string;
            /**
             * Format: date-time
             * @description 고친 시각
             */
            updatedAt: string;
        };
        /** @description 여러 FAQ 켜기·끄기 */
        FaqEnabledRequest: {
            /**
             * @description FAQ ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
            /** @description 켜짐 */
            enabled: boolean;
        };
        /** @description moa: 코드 그룹 바꾸기 요청. 그룹 코드는 바꾸지 않는다 */
        CodeGroupModifyRequest: {
            /**
             * @description 이름
             * @example 이벤트 분류
             */
            name: string;
            /** @description 설명 */
            description?: string;
            /** @description 사용 여부. false면 화면용 목록이 빈 목록이다 */
            enabled: boolean;
        };
        /** @description 코드 그룹 (moa: specs/004-admin-codes FR-004·FR-008) */
        CodeGroupListResponse: {
            /**
             * @description 그룹 코드
             * @example GAME_GENRE
             */
            groupCode: string;
            /**
             * @description 이름
             * @example 게임 장르
             */
            name: string;
            /** @description 설명 */
            description?: string;
            /** @description moa: 사용 여부. false면 화면용 목록이 빈 목록이다 */
            enabled: boolean;
        };
        /** @description 코드 바꾸기 요청. 코드 값 자체는 바꾸지 않는다 */
        CodeModifyRequest: {
            /**
             * @description 이름
             * @example 결제 완료
             */
            name: string;
            /**
             * Format: int32
             * @description 정렬 순서. moa: 비우면 그대로
             * @example 10
             */
            sortOrder?: number;
            /** @description 사용 여부. false면 화면 목록에서 빠진다 */
            enabled: boolean;
        };
        /** @description 코드 */
        CodeListResponse: {
            /**
             * @description 코드
             * @example PAID
             */
            code: string;
            /**
             * @description 이름
             * @example 결제 완료
             */
            name: string;
            /**
             * Format: int32
             * @description 정렬 순서
             * @example 10
             */
            sortOrder: number;
            /** @description 사용 여부 */
            enabled: boolean;
        };
        /** @description moa: 그룹 안 순서 바꾸기 한 줄 */
        CodeOrderRequest: {
            /**
             * @description 코드
             * @example 001
             */
            code: string;
            /**
             * Format: int32
             * @description 정렬 순서
             * @example 0
             */
            sortOrder: number;
        };
        /** @description moa: 한 그룹 안 여러 항목의 사용 여부 한꺼번에 바꾸기 요청 */
        CodeEnabledRequest: {
            /**
             * @description 코드들
             * @example [
             *       "001",
             *       "002"
             *     ]
             */
            codes: string[];
            /** @description 사용 여부 */
            enabled: boolean;
        };
        /** @description moa: 그룹 순서 바꾸기 한 줄 (specs/004-admin-codes FR-005) */
        CodeGroupOrderRequest: {
            /**
             * @description 그룹 코드
             * @example GAME_GENRE
             */
            groupCode: string;
            /**
             * Format: int32
             * @description 그룹 순서
             * @example 0
             */
            sortOrder: number;
        };
        /** @description 배너 등록·고치기 (specs/016-banner-popup FR-003) */
        BannerSaveRequest: {
            /**
             * @description 이름 (관리 목록에서 알아보는 이름)
             * @example 윈터컵 참가 신청
             */
            name: string;
            /** @description 넓은 화면 이미지 주소 (rich-text 이미지 올리기의 url). JPG·PNG·WebP */
            wideImageUrl: string;
            /** @description 좁은 화면 이미지 주소. 비면 넓은 화면 이미지를 쓴다 */
            narrowImageUrl?: string;
            /**
             * @description 대체 문구
             * @example moa 윈터컵 5인 팀 대회 참가 신청
             */
            altText: string;
            /**
             * @description 연결 주소. /로 시작하는 내부 주소나 http·https 주소
             * @example /notices/42
             */
            linkUrl?: string;
            /**
             * Format: date-time
             * @description 노출 시작 일시
             * @example 2026-12-01T10:00:00+09:00
             */
            startsAt: string;
            /**
             * Format: date-time
             * @description 노출 끝 일시. 비면 끌 때까지. 있으면 시작보다 뒤
             * @example 2026-12-10T23:59:00+09:00
             */
            endsAt?: string;
            /**
             * Format: int32
             * @description 순서 (작을수록 먼저)
             * @example 0
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
        };
        /** @description 배너 (관리) */
        BannerAdminResponse: {
            /**
             * Format: int64
             * @description 배너 ID
             */
            id: number;
            /** @description 이름 */
            name: string;
            /** @description 넓은 화면 이미지 주소 */
            wideImageUrl: string;
            /** @description 좁은 화면 이미지 주소. 없으면 넓은 화면 이미지를 쓴다 */
            narrowImageUrl?: string;
            /** @description 대체 문구 */
            altText: string;
            /** @description 연결 주소 */
            linkUrl?: string;
            /**
             * Format: date-time
             * @description 노출 시작 일시
             */
            startsAt: string;
            /**
             * Format: date-time
             * @description 노출 끝 일시. 없으면 끌 때까지
             */
            endsAt?: string;
            /**
             * Format: int32
             * @description 순서
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "SCHEDULED" | "ACTIVE" | "ENDED" | "DISABLED";
            /**
             * Format: date-time
             * @description 등록한 시각
             */
            createdAt: string;
            /**
             * Format: date-time
             * @description 고친 시각
             */
            updatedAt: string;
        };
        /** @description 여러 배너 켜기·끄기 */
        BannerEnabledRequest: {
            /**
             * @description 배너 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
            /** @description 켜짐 */
            enabled: boolean;
        };
        /** @description 회원 탈퇴 요청 */
        WithdrawalRequest: {
            /**
             * @description 지금 비밀번호. 비밀번호가 있는 계정은 필수, 소셜로만 가입한 계정은 보내지 않는다
             * @example member1234!
             */
            password: string;
            /**
             * @description 확인 문구. "탈퇴하겠습니다"와 같아야 한다(앞뒤 공백 무시)
             * @example 탈퇴하겠습니다
             */
            confirmation: string;
        };
        /** @description 회원 탈퇴 결과 */
        WithdrawalResponse: {
            /**
             * Format: date-time
             * @description 완전 삭제 예정 시각. 이때까지 다시 로그인해 복구할 수 있다
             */
            purgeAt: string;
        };
        /** @description 오류 응답 */
        ErrorResponse: {
            /**
             * @description 에러 코드
             * @example V001
             */
            code: string;
            /** @description 기본 설명 문장. 로그·API 문서용이고 화면에 쓰지 않는다. 화면 문구는 code로 고른다 */
            message: string;
            /**
             * Format: date-time
             * @description 발생 시각
             */
            timestamp: string;
            /** @description 요청 경로 */
            path: string;
            /** @description 요청 추적 ID. 서버 로그와 같은 값 */
            traceId?: string;
            /** @description 필드별 검증 오류. V001일 때만 있다 */
            errors?: components["schemas"]["FieldError"][];
            /**
             * @description 화면 안내에 끼울 값. 값이 필요한 오류만 있다 (문장이 아닌 데이터, 시각은 ISO-8601)
             * @example {
             *       "lockedUntil": "2026-10-10T14:30:00+09:00"
             *     }
             */
            details?: {
                [key: string]: unknown;
            };
        };
        /** @description 필드별 검증 오류 */
        FieldError: {
            /**
             * @description 필드
             * @example email
             */
            field: string;
            /** @description 사유 */
            message: string;
        };
        /** @description moa 010: 소셜 연결 시작. 브라우저가 이 주소로 이동한다 */
        SocialConnectStartResponse: {
            /**
             * @description 제공자 인가로 가는 주소
             * @example /api/v1/auth/oauth/google/authorize?mode=link
             */
            authorizeUrl: string;
        };
        /** @description 소셜 연결 하나 */
        Account: {
            /**
             * @description 제공자
             * @example GOOGLE
             * @enum {string}
             */
            provider: "GOOGLE" | "NAVER";
            /**
             * @description 제공자가 준 이메일 (본인에게만 보인다)
             * @example kim@example.com
             */
            email: string;
            /**
             * Format: date-time
             * @description 연결한 시각 (시간대 포함)
             */
            linkedAt: string;
        };
        /** @description moa 010: 내 소셜 연결 (계정 관리 탭) */
        SocialAccountsResponse: {
            /** @description 켜진 제공자 중 연결된 것. 먼저 연결한 순서 */
            accounts: components["schemas"]["Account"][];
            /** @description 비밀번호로 로그인하는 계정인지. 거짓이고 연결이 하나뿐이면 해제할 수 없다 */
            hasPassword: boolean;
        };
        /** @description 올린 본문 이미지 */
        RichTextImageUploadResponse: {
            /**
             * @description 이미지 ID
             * @example 3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c
             */
            id: string;
            /**
             * @description 본문 img src에 그대로 넣을 주소
             * @example /api/v1/rich-text/images/3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c
             */
            url: string;
        };
        /** @description 파티 만들기 (specs/008-party US1, US10) */
        PartyCreateRequest: {
            /**
             * @description 게임 코드 (GAME)
             * @example LOL
             */
            gameCode: string;
            /** @description 모드 코드 (<게임>_MODE) */
            modeCode: string;
            /** @description 최소 티어 코드 (<게임>_TIER) */
            tierMinCode: string;
            /** @description 최대 티어 코드 (<게임>_TIER) */
            tierMaxCode: string;
            /** @description 제목 1~50자 */
            title: string;
            /** @description 소개 0~1000자 */
            description: string;
            /**
             * Format: int32
             * @description 모집 인원 (방장 포함) 2~10. 포지션 조건이 있으면 쓰지 않고 자리의 합으로 정한다
             */
            capacity: number;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "PRIVATE";
            /** @description 모집할 포지션. 비우면 포지션 조건이 없다 */
            positions: components["schemas"]["PartyPositionRequest"][];
            /** @description 방장 포지션. 포지션 조건이 있으면 필요하다. positions에 없으면 1자리를 더한다 (롤) */
            hostPositionCode: string;
        };
        /** @description 채팅 보내기 (specs/008-party US9) */
        PartyMessageCreateRequest: {
            /** @description 내용 1~500자. 글자만 */
            content: string;
        };
        /** @description 파티 메시지 */
        PartyMessageResponse: {
            /**
             * Format: int64
             * @description 메시지 ID (커서)
             */
            id: number;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "CHAT" | "SYSTEM";
            /** @description 보낸 회원. SYSTEM이면 null */
            sender: components["schemas"]["PartyUserResponse"];
            /** @description 내용. SYSTEM이면 null */
            content: string;
            /**
             * @description 안내 종류. CHAT이면 null
             * @enum {string}
             */
            systemEvent: "JOINED" | "LEFT" | "KICKED" | "HOST_CHANGED";
            /** @description 안내의 대상 회원. CHAT이면 null */
            subject: components["schemas"]["PartyUserResponse"];
            /**
             * Format: date-time
             * @description 보낸 시각
             */
            sentAt: string;
        };
        /** @description 참가·초대 입장 (specs/008-party US3, US4, US10). 조건이 없는 파티면 비워 보낸다 */
        PartyMemberCreateRequest: {
            /** @description 고른 빈 포지션. 포지션 조건이 있으면 필요하다 */
            positionCode: string;
            /** @description 내 티어 (선택). 범위 밖이어도 막지 않는다 */
            tierCode: string;
        };
        /** @description 승인 파티에 참가 신청 (specs/008-party US5). 조건이 없는 파티면 비워 보낸다 */
        PartyJoinRequestCreateRequest: {
            /** @description 고른 빈 포지션. 포지션 조건이 있으면 필요하다 */
            positionCode: string;
            /** @description 내 티어 (선택) */
            tierCode: string;
        };
        /** @description 받은 신청 */
        PartyJoinRequestCreateResponse: {
            /**
             * Format: int64
             * @description 신청 ID
             */
            joinRequestId: number;
        };
        /** @description 회원 초대 (specs/008-party US11) */
        PartyInvitationCreateRequest: {
            /**
             * Format: int64
             * @description 초대할 회원 ID (회원 찾기에서 고른다)
             */
            userId: number;
        };
        /** @description 보낸 초대 */
        PartyInvitationCreatedResponse: {
            /**
             * Format: int64
             * @description 초대 ID
             */
            invitationId: number;
        };
        /** @description 구독 키 (base64url) */
        Keys: {
            p256dh: string;
            auth: string;
        };
        /** @description 이 브라우저의 웹 푸시 구독 (PushSubscription.toJSON()) */
        PushSubscriptionRequest: {
            /** @description 브라우저 푸시 서비스 주소 */
            endpoint: string;
            /** @description 구독 키 */
            keys: components["schemas"]["Keys"];
        };
        /** @description 1:1 문의 쓰기 (specs/017-customer-center FR-007) */
        InquiryCreateRequest: {
            /**
             * @description 분류 (SUPPORT_CATEGORY 항목 코드)
             * @example ACCOUNT
             */
            categoryCode: string;
            /**
             * @description 제목
             * @example 로그인이 안 돼요
             */
            title: string;
            /**
             * @description 내용 (서식 없는 글, 줄바꿈 유지)
             * @example 어제부터 구글 로그인이 실패해요.
             */
            content: string;
            /**
             * @description 첨부 이미지 주소 (본문 이미지 올리기로 받은 url), 다섯 장까지
             * @example [
             *       "/api/v1/rich-text/images/3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c"
             *     ]
             */
            imageUrls: string[];
        };
        /** @description 내 문의 (회원). 답변한 관리자는 보이지 않는다 (FR-008) */
        MyInquiryResponse: {
            /**
             * Format: int64
             * @description 문의 ID
             */
            id: number;
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 */
            categoryName: string;
            /** @description 제목 */
            title: string;
            /** @description 내용 (서식 없는 글) */
            content: string;
            /** @description 첨부 이미지 주소 */
            imageUrls: string[];
            /**
             * @description 상태
             * @enum {string}
             */
            status: "WAITING" | "ANSWERED";
            /**
             * Format: date-time
             * @description 쓴 시각
             */
            createdAt: string;
            /** @description 답변 HTML (저장 때 걸렀다). 답변 대기면 없다 */
            answer?: string;
            /**
             * Format: date-time
             * @description 답변 시각
             */
            answeredAt?: string;
            /** @description 지울 수 있는지 (답변 대기) */
            deletable: boolean;
        };
        /** @description 길드장 넘기기 (specs/024-guild US5-AC5) */
        GuildOwnerRequest: {
            /**
             * Format: int64
             * @description 새 길드장 회원 ID
             */
            userId: number;
        };
        /** @description 길드 가입 신청 (specs/024-guild FR-008) */
        GuildJoinRequestCreateRequest: {
            /** @description 한마디 0~200자 */
            message: string;
        };
        /** @description 만든 가입 신청 */
        GuildJoinRequestCreatedResponse: {
            /**
             * Format: int64
             * @description 신청 ID
             */
            joinRequestId: number;
        };
        /** @description 길드 초대 (specs/024-guild FR-012) */
        GuildInvitationCreateRequest: {
            /**
             * Format: int64
             * @description 초대할 회원 ID (회원 찾기에서 고름)
             */
            userId: number;
        };
        /** @description 보낸 길드 초대 */
        GuildInvitationCreatedResponse: {
            /**
             * Format: int64
             * @description 초대 ID
             */
            invitationId: number;
        };
        /** @description 길드 채널에 메시지 보내기 (specs/024-guild FR-014) */
        GuildMessageCreateRequest: {
            /** @description 내용 1~1000자. 글자만 */
            content: string;
        };
        /** @description 길드 메시지 */
        GuildMessageResponse: {
            /**
             * Format: int64
             * @description 메시지 ID (커서)
             */
            id: number;
            /**
             * Format: int64
             * @description 채널 ID
             */
            channelId: number;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "CHAT" | "SYSTEM";
            /** @description 보낸 회원. SYSTEM이면 null */
            sender: components["schemas"]["GuildUserResponse"];
            /** @description 내용. SYSTEM이면 null */
            content: string;
            /**
             * @description 안내 종류. CHAT이면 null
             * @enum {string}
             */
            systemEvent: "JOINED" | "LEFT" | "KICKED" | "ROLE_CHANGED" | "OWNER_CHANGED";
            /** @description 안내의 대상 회원. CHAT이면 null */
            subject: components["schemas"]["GuildUserResponse"];
            /**
             * Format: date-time
             * @description 보낸 시각
             */
            sentAt: string;
        };
        /** @description 토큰 재발급·로그아웃 요청. 앱만 본문을 보낸다. 웹은 쿠키로 보내므로 본문이 없다 */
        AuthRefreshRequest: {
            /** @description 리프레시 토큰 (앱) */
            refreshToken?: string;
        };
        /** @description 토큰 발급 응답 */
        AuthRefreshResponse: {
            /** @description 액세스 토큰 */
            accessToken: string;
            /**
             * @description 토큰 유형
             * @example Bearer
             */
            tokenType: string;
            /**
             * Format: int64
             * @description 액세스 토큰 남은 시간(초)
             * @example 900
             */
            expiresIn: number;
            /** @description 리프레시 토큰. 앱(X-Client-Type: app)에만 준다 */
            refreshToken?: string;
        };
        /** @description 동의한 약관 하나 */
        Agreement: {
            /**
             * @description 종류 (SERVICE, PRIVACY)
             * @example SERVICE
             */
            type: string;
            /**
             * @description 동의한 버전 (GET /api/v1/terms)
             * @example draft
             */
            version: string;
        };
        /** @description 아이디·비밀번호 가입 요청 */
        EmailSignUpRequest: {
            /**
             * @description 로그인 아이디. 영문 소문자로 시작하는 4~20자 영문 소문자·숫자·_ (대문자는 소문자로 바꾼다)
             * @example moa_user
             */
            loginId: string;
            /**
             * @description 비밀번호. 8~100자, 영문·숫자 각 1개 이상, 아이디와 다름
             * @example moa12345
             */
            password: string;
            /**
             * @description 닉네임. 다른 회원과 겹쳐도 된다
             * @example 모아
             */
            nickname: string;
            /** @description 동의한 약관. SERVICE·PRIVACY 둘 다 현재 버전이어야 한다 */
            agreements: components["schemas"]["Agreement"][];
        };
        /** @description 인증 코드 받기 요청 */
        EmailCodeRequest: {
            /**
             * Format: email
             * @description 이메일
             * @example a@b.com
             */
            email: string;
        };
        /** @description 인증 코드 받기 응답 */
        EmailCodeResponse: {
            /**
             * Format: int64
             * @description 코드가 유효한 초
             * @example 600
             */
            expiresInSeconds: number;
            /**
             * Format: int64
             * @description 다시 받을 수 있을 때까지 초
             * @example 60
             */
            resendAfterSeconds: number;
        };
        /** @description 인증 코드 확인 요청 */
        EmailCodeVerifyRequest: {
            /**
             * Format: email
             * @description 이메일
             * @example a@b.com
             */
            email: string;
            /**
             * @description 메일로 받은 6자리 숫자
             * @example 123456
             */
            code: string;
        };
        /** @description 가입 이메일 인증 완료. 다음 화면과 그 화면에 보일 값 */
        SignUpEmailVerifiedResponse: {
            /**
             * @description 인증한 이메일 (공백 제거·소문자)
             * @example a@b.com
             */
            email: string;
            /**
             * @description 다음 화면. ACCOUNT: 새 가입 계정 정보, ADD_CREDENTIALS: 소셜 계정에 아이디·비밀번호 더하기 (FR-025)
             * @example ACCOUNT
             * @enum {string}
             */
            next: "ACCOUNT" | "ADD_CREDENTIALS";
            /** @description ADD_CREDENTIALS일 때 그 계정의 닉네임 */
            nickname?: string | null;
            /**
             * @description ADD_CREDENTIALS일 때 그 계정의 닉네임 태그
             * @example 0421
             */
            nicknameTag?: string | null;
            /** @description ADD_CREDENTIALS일 때 연결된 제공자. ACCOUNT면 빈 목록 */
            providers: ("GOOGLE" | "NAVER")[];
            /**
             * Format: date-time
             * @description ADD_CREDENTIALS일 때 그 계정이 다음에 닉네임을 바꿀 수 있는 시각. 지금 바꿀 수 있으면 null (009 FR-004, 2026-12-12)
             */
            nicknameChangeableAt?: string | null;
        };
        /** @description 소셜 계정에 아이디·비밀번호 더하기 요청 */
        EmailCredentialsRequest: {
            /**
             * @description 로그인 아이디. 영문 소문자로 시작하는 4~20자 영문 소문자·숫자·_ (대문자는 소문자로 바꾼다)
             * @example moa_user
             */
            loginId: string;
            /**
             * @description 비밀번호. 8~100자, 영문·숫자 각 1개 이상, 아이디와 다름
             * @example moa12345
             */
            password: string;
            /**
             * @description 새로 정할 닉네임. 없거나 공백뿐이면 지금 닉네임 그대로. 규칙은 009 닉네임 바꾸기와 같다(B202 변경 간격 포함)
             * @example 모아
             */
            nickname?: string | null;
        };
        /** @description 새 비밀번호 요청 */
        PasswordResetRequest: {
            /**
             * @description 새 비밀번호. 8~100자, 영문과 숫자를 하나 이상씩
             * @example moa12345
             */
            newPassword: string;
        };
        /** @description 재설정 코드 확인 결과 */
        PasswordResetVerifiedResponse: {
            /**
             * @description 아이디
             * @example moa_user
             */
            loginId: string;
        };
        /** @description 소셜 가입 요청 */
        OAuthSignUpRequest: {
            /**
             * @description 닉네임. 2~12자 한글·영문·숫자·_ (잠정). 다른 회원과 겹쳐도 된다
             * @example 모아_01
             */
            nickname: string;
            /** @description 동의한 약관. SERVICE·PRIVACY 둘 다 현재 버전이어야 한다 */
            agreements: components["schemas"]["Agreement"][];
        };
        /** @description 로그인 연동 요청 */
        SocialLinkRequest: {
            /** @description 연동할 계정의 비밀번호 */
            password: string;
        };
        /** @description 소셜 이메일 코드 확인 요청 */
        SocialEmailCodeVerifyRequest: {
            /**
             * @description 메일로 받은 6자리 숫자
             * @example 123456
             */
            code: string;
        };
        /** @description 소셜 이메일 코드 확인 결과 */
        SocialEmailVerifiedResponse: {
            /**
             * @description 다음 화면. SIGN_UP: 닉네임 화면(/sign-up/nickname), LINK: 연동 화면(/sign-in/link)
             * @example SIGN_UP
             * @enum {string}
             */
            next: "SIGN_UP" | "LINK";
        };
        /** @description 로그인 요청 */
        AuthLoginRequest: {
            /**
             * @description 로그인 아이디
             * @example user
             */
            loginId: string;
            /**
             * @description 비밀번호
             * @example user1234!
             */
            password: string;
        };
        /** @description 사용자 만들기 요청. 비밀번호는 서버가 임시로 만든다 */
        UserCreateRequest: {
            /**
             * @description 로그인 아이디. 영문·숫자·점·밑줄·하이픈 3~50자
             * @example hong
             */
            loginId: string;
            /**
             * @description 이름
             * @example 홍길동
             */
            name: string;
            /**
             * @description 시스템 역할. ADMIN은 ADMIN만 줄 수 있다
             * @example USER
             * @enum {string}
             */
            role: "USER" | "ADMIN";
        };
        /** @description 만든 사용자와 임시 비밀번호 */
        UserCreateResponse: {
            /** @description 만든 사용자 */
            user: components["schemas"]["UserAdminResponse"];
            /**
             * @description 임시 비밀번호. 이 응답에서만 보인다. 사용자는 다음 로그인 때 바꿔야 한다
             * @example aB3$kP9mQ2xZ
             */
            temporaryPassword: string;
        };
        /** @description moa 021: 회원 정지 (이미 정지 중이면 바꾸기) */
        UserSuspendRequest: {
            /**
             * @description 정지 종류
             * @example READ_ONLY
             * @enum {string}
             */
            type: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * @description 정지 기간
             * @example DAYS_7
             * @enum {string}
             */
            period: "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT";
            /**
             * @description 정지 사유. 앞뒤 공백을 뺀 2~200자. 회원에게 메일·정지 띠 자세히로 보인다
             * @example 욕설 반복
             */
            reason: string;
        };
        /** @description moa 021: 정지 결과 */
        UserSuspendResponse: {
            /** @description 건 정지 */
            suspension: components["schemas"]["UserSuspensionResponse"];
            /**
             * @description 알림 메일을 보낸 곳 (MEMBER_EMAIL·SOCIAL_EMAIL·NONE). 주소 원문은 없다
             * @enum {string}
             */
            noticeChannel: "MEMBER_EMAIL" | "SOCIAL_EMAIL" | "NONE";
        };
        /** @description moa 021: 정지 */
        UserSuspensionResponse: {
            /**
             * @description 정지 종류
             * @enum {string}
             */
            type: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * @description 정지 기간
             * @enum {string}
             */
            period: "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT";
            /**
             * Format: date-time
             * @description 시작 시각
             */
            startedAt: string;
            /**
             * Format: date-time
             * @description 끝 시각. 영구면 null
             */
            endsAt?: string;
            /** @description 사유 */
            reason: string;
        };
        /** @description moa 018: 지운 사용자 복구 요청. 본문 없이 보내도 된다 */
        UserRestoreRequest: {
            /**
             * @description 관리자 잠금도 같이 풀지. 없으면 false(잠금은 그대로)
             * @example true
             */
            unlock?: boolean | null;
        };
        /** @description 임시 비밀번호 */
        TemporaryPasswordResponse: {
            /**
             * @description 임시 비밀번호. 이 응답에서만 보인다. 사용자는 다음 로그인 때 바꿔야 한다
             * @example aB3$kP9mQ2xZ
             */
            temporaryPassword: string;
        };
        /** @description moa: 사용자 ID 목록과 삭제 사유 (한꺼번에 지우기) */
        UserIdsRequest: {
            /**
             * @description 사용자 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
            /**
             * @description moa 018: 삭제 사유. 앞뒤 공백을 뺀 2~200자. 모두에게 같다
             * @example 운영 정책 위반
             */
            reason: string;
        };
        /** @description 역할 만들기 요청 */
        RoleCreateRequest: {
            /**
             * @description 역할 코드. 영문 대문자·숫자·밑줄, 만든 뒤 바꾸지 않는다
             * @example MANAGER
             */
            code: string;
            /**
             * @description 이름
             * @example 운영 매니저
             */
            name: string;
            /** @description 설명 */
            description?: string;
            /**
             * @description 묶을 권한 키. 등록되지 않은 키는 V001
             * @example [
             *       "CODE_MANAGE"
             *     ]
             */
            permissions: string[];
        };
        /** @description moa: 구성원으로 더하거나 뺄 사용자 ID 목록 */
        RoleMembersRequest: {
            /**
             * @description 사용자 ID들
             * @example [
             *       10,
             *       11
             *     ]
             */
            userIds: number[];
        };
        /** @description moa: 역할 ID 목록 (한꺼번에 지우기) */
        RoleIdsRequest: {
            /**
             * @description 역할 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
        };
        /** @description 팝업 ID 목록 (한꺼번에 지우기) */
        PopupIdsRequest: {
            /**
             * @description 팝업 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
        };
        /** @description 공지 만들기 */
        NoticeCreateRequest: {
            /**
             * @description 제목
             * @example 점검 안내
             */
            title: string;
            /** @description 본문 HTML. 허용한 서식만 남기고 걸러 저장한다 (rich-text) */
            content: string;
            /** @description 상단 고정 */
            pinned: boolean;
            /** @description true면 바로 게시, false면 임시 저장 */
            publish: boolean;
        };
        /** @description 공지 ID 목록 (한꺼번에 지우기) */
        NoticeIdsRequest: {
            /**
             * @description 공지 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
        };
        /** @description 메뉴 만들기 요청 */
        MenuCreateRequest: {
            /**
             * Format: int64
             * @description 부모 메뉴 ID. 없으면 1단계
             */
            parentId?: number;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /**
             * @description moa: 가리키는 연결 화면 키 (GET /api/v1/admin/screens). 비우면 묶음 메뉴(1단계만). 등록되지 않았거나 대상이 다르면 V001
             * @example ADMIN_CODES
             */
            screenKey?: string;
            /**
             * @description 아이콘 이름
             * @example list
             */
            icon?: string;
            /**
             * Format: int32
             * @description 정렬 순서. 작을수록 앞
             * @example 10
             */
            sortOrder: number;
            /**
             * @description moa: 메뉴 대상 (ADMIN 관리 셸, USER 사용자 셸). 비우면 ADMIN. 하위 메뉴는 보낸 값과 상관없이 부모를 따른다
             * @example ADMIN
             * @enum {string}
             */
            audience?: "ADMIN" | "USER";
            /**
             * @description moa: 사용자 화면 메뉴의 공개 범위 (PUBLIC 모두, MEMBER 로그인한 사용자). 사용자 화면 메뉴는 필수, 로그인이 필요한 연결 화면은 MEMBER만(V001). 관리 메뉴·묶음 메뉴는 버린다
             * @example PUBLIC
             * @enum {string}
             */
            visibility?: "PUBLIC" | "MEMBER";
        };
        /** @description moa: 메뉴 ID 목록 (한꺼번에 지우기) */
        MenuIdsRequest: {
            /**
             * @description 메뉴 ID들
             * @example [
             *       3,
             *       4
             *     ]
             */
            ids: number[];
        };
        /** @description 금칙어 일괄 등록 */
        ForbiddenWordBulkRequest: {
            /** @description 한 줄에 키워드 하나. 빈 줄은 세지 않고, 500줄까지 */
            text?: string;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "PROFANITY" | "RESERVED" | "EXCEPTION";
            /**
             * @description 처리 방식. 추가와 같은 규칙
             * @enum {string}
             */
            action?: "BLOCK" | "MASK";
        };
        /** @description 금칙어 일괄 등록 결과 */
        ForbiddenWordBulkResponse: {
            /**
             * Format: int32
             * @description 등록한 수
             */
            createdCount: number;
            /**
             * Format: int32
             * @description 건너뛴 수 (이미 있음, 겹친 줄, 글자가 없는 줄, 30자 넘는 줄)
             */
            skippedCount: number;
        };
        /** @description FAQ ID 목록 (한꺼번에 지우기) */
        FaqIdsRequest: {
            /**
             * @description FAQ ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
        };
        /** @description 코드 그룹 만들기 요청. moa: 사용 중으로 만든다 */
        CodeGroupCreateRequest: {
            /**
             * @description 그룹 코드. 영문 대문자로 시작, 대문자·숫자·밑줄. 만든 뒤 바꾸지 않는다
             * @example EVENT_TYPE
             */
            groupCode: string;
            /**
             * @description 이름
             * @example 이벤트 분류
             */
            name: string;
            /** @description 설명 */
            description?: string;
        };
        /** @description 코드 만들기 요청 */
        CodeCreateRequest: {
            /**
             * @description 코드. 영문 대문자·숫자·밑줄. moa: 필수(자동 순번 없음, specs/004-admin-codes FR-006)
             * @example PAID
             */
            code: string;
            /**
             * @description 이름
             * @example 결제 완료
             */
            name: string;
            /**
             * Format: int32
             * @description 정렬 순서. 작을수록 앞. moa: 비우면 그룹 맨 뒤
             * @example 10
             */
            sortOrder?: number;
        };
        /** @description 배너 ID 목록 (한꺼번에 지우기) */
        BannerIdsRequest: {
            /**
             * @description 배너 ID들
             * @example [
             *       1,
             *       2
             *     ]
             */
            ids: number[];
        };
        /** @description 사용자 */
        UserGetResponse: {
            /**
             * Format: int64
             * @description 사용자 ID
             * @example 3
             */
            id: number;
            /**
             * @description 로그인 아이디
             * @example user
             */
            loginId: string;
            /**
             * @description 이름
             * @example 사용자
             */
            name: string;
            /**
             * @description 역할
             * @example USER
             * @enum {string}
             */
            role: "USER" | "ADMIN";
            /** @description 임시 비밀번호를 받아 바꿔야 한다. true면 화면이 비밀번호 변경으로 보낸다 */
            passwordChangeRequired: boolean;
            /** @description moa: 비밀번호가 있는지. 없으면(소셜 회원) 비밀번호 변경을 숨긴다 (010 US2-AC3) */
            hasPassword: boolean;
            /**
             * @description moa: 계정 바 아바타 키. 프로필이 없거나 목록에서 빠진 키면 default (009 FR-014)
             * @example default
             */
            avatar: string;
            /** @description moa: 마이페이지를 쓸 수 있는지. 관리자 계정(ADMIN)이면 거짓 (009 FR-016) */
            mypageAllowed: boolean;
        };
        /** @description 내 정지 (읽기 전용 정지 띠, 접속 차단은 로그인되지 않아 여기 오지 않는다) */
        MySuspensionResponse: {
            /**
             * @description 정지 종류
             * @enum {string}
             */
            type: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * Format: date-time
             * @description 정지 끝 시각. 영구면 null
             */
            endsAt?: string;
            /** @description 정지 사유 (본인에게만 보인다) */
            reason: string;
            /** @description 운영 이메일. 설정이 없으면 null */
            supportEmail?: string;
        };
        MyPermissionResponse: {
            permissions: string[];
        };
        /** @description 약관 하나 */
        Item: {
            /**
             * @description 종류 (SERVICE 이용약관, PRIVACY 개인정보 수집·이용)
             * @example SERVICE
             */
            type: string;
            /**
             * @description 현재 버전. 프론트가 이 버전의 문안을 고른다
             * @example draft
             */
            version: string;
            /** @description 필수 동의인지 */
            required: boolean;
        };
        /** @description 가입 때 동의받을 현재 약관 */
        TermsResponse: {
            terms: components["schemas"]["Item"][];
        };
        /** @description 숏폼 목록의 한 묶음 */
        ShortformSliceResponse: {
            /** @description 숏폼 */
            items: components["schemas"]["ShortformResponse"][];
            /** @description 다음 묶음 커서. 더 없으면 null */
            nextCursor: string;
        };
        /** @description 기본 아바타 목록 */
        AvatarListResponse: {
            /** @description 아바타 키 (순서대로). 그림은 프론트 /avatars/<키>.svg */
            avatars: string[];
        };
        /** @description 페이징 응답 */
        PageResponsePartyListResponse: {
            /** @description 항목 */
            content: components["schemas"]["PartyListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 모집 페이지 카드 */
        PartyListResponse: {
            /**
             * Format: int64
             * @description 파티 ID
             */
            id: number;
            /** @description 게임 코드 */
            gameCode: string;
            /** @description 모드 코드 */
            modeCode: string;
            /** @description 제목 */
            title: string;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "PRIVATE";
            /**
             * Format: int32
             * @description 현재 인원
             */
            memberCount: number;
            /**
             * Format: int32
             * @description 모집 인원 (방장 포함)
             */
            capacity: number;
            /** @description 빈 포지션 */
            openPositions: components["schemas"]["PartyOpenPositionResponse"][];
            /** @description 최소 티어 코드 */
            tierMinCode: string;
            /** @description 최대 티어 코드 */
            tierMaxCode: string;
            /** @description 방장 */
            host: components["schemas"]["PartyUserResponse"];
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
        };
        /** @description 메시지 묶음 */
        PartyMessagePageResponse: {
            /** @description 메시지. 오래된 것부터 */
            items: components["schemas"]["PartyMessageResponse"][];
            /** @description 이 방향으로 더 있는지 */
            hasMore: boolean;
        };
        /** @description 방장의 신청 목록 한 줄 */
        PartyJoinRequestListResponse: {
            /**
             * Format: int64
             * @description 신청 ID
             */
            joinRequestId: number;
            /** @description 신청한 회원 */
            user: components["schemas"]["PartyUserResponse"];
            /** @description 고른 포지션 */
            positionCode: string;
            /** @description 적은 티어 */
            tierCode: string;
            /**
             * Format: date-time
             * @description 신청 시각
             */
            appliedAt: string;
        };
        /** @description 내가 속한 파티 */
        MyPartyCardResponse: {
            /**
             * Format: int64
             * @description 파티 ID
             */
            id: number;
            /** @description 게임 코드 */
            gameCode: string;
            /** @description 모드 코드 */
            modeCode: string;
            /** @description 제목 */
            title: string;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "PRIVATE";
            /**
             * Format: int32
             * @description 현재 인원
             */
            memberCount: number;
            /**
             * Format: int32
             * @description 모집 인원 (방장 포함)
             */
            capacity: number;
            /** @description 빈 포지션 */
            openPositions: components["schemas"]["PartyOpenPositionResponse"][];
            /** @description 최소 티어 코드 */
            tierMinCode: string;
            /** @description 최대 티어 코드 */
            tierMaxCode: string;
            /** @description 방장 */
            host: components["schemas"]["PartyUserResponse"];
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
            /**
             * @description 내 역할
             * @enum {string}
             */
            myRole: "HOST" | "MEMBER";
        };
        /** @description 초대한 파티 요약 */
        MyPartyInvitationParty: {
            /**
             * Format: int64
             * @description 파티 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /** @description 게임 코드 */
            gameCode: string;
            /** @description 포지션 조건이 있는지. 있으면 수락할 때 포지션을 고른다 */
            positionEnabled: boolean;
        };
        /** @description 받은 초대 (specs/008-party US11) */
        MyPartyInvitationResponse: {
            /**
             * Format: int64
             * @description 초대 ID
             */
            invitationId: number;
            /** @description 초대한 파티 */
            party: components["schemas"]["MyPartyInvitationParty"];
            /** @description 초대한 회원 */
            inviter: components["schemas"]["PartyUserResponse"];
            /**
             * Format: date-time
             * @description 받은 시각
             */
            invitedAt: string;
            /**
             * Format: date-time
             * @description 만료 시각 (받은 뒤 24시간)
             */
            expiresAt: string;
        };
        /** @description 신청한 파티 요약 */
        MyPartyJoinRequestPartyResponse: {
            /**
             * Format: int64
             * @description 파티 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /** @description 게임 코드 */
            gameCode: string;
        };
        /** @description 내 대기 신청 */
        MyPartyJoinRequestResponse: {
            /**
             * Format: int64
             * @description 신청 ID
             */
            joinRequestId: number;
            /** @description 신청한 파티 */
            party: components["schemas"]["MyPartyJoinRequestPartyResponse"];
            /** @description 고른 포지션 */
            positionCode: string;
            /**
             * Format: date-time
             * @description 신청 시각
             */
            appliedAt: string;
        };
        /** @description 내 파티 */
        MyPartyResponse: {
            /** @description 지금 속한 파티. 없으면 null */
            party: components["schemas"]["MyPartyCardResponse"];
            /** @description 대기 중인 신청. 신청순 */
            joinRequests: components["schemas"]["MyPartyJoinRequestResponse"][];
            /** @description 받은 초대. 대기 중이고 만료되지 않은 것만 받은 순 (US11) */
            invitations: components["schemas"]["MyPartyInvitationResponse"][];
        };
        /** @description 초대 미리보기 */
        PartyInvitePreviewResponse: {
            /**
             * Format: int64
             * @description 파티 ID
             */
            id: number;
            /** @description 게임 코드 */
            gameCode: string;
            /** @description 모드 코드 */
            modeCode: string;
            /** @description 제목 */
            title: string;
            /** @description 방장 */
            host: components["schemas"]["PartyUserResponse"];
            /**
             * Format: int32
             * @description 현재 인원
             */
            memberCount: number;
            /**
             * Format: int32
             * @description 모집 인원 (방장 포함)
             */
            capacity: number;
            /** @description 포지션 자리와 차지한 수 */
            positions: components["schemas"]["PartyPositionResponse"][];
            /** @description 보는 회원과의 관계 */
            me: components["schemas"]["PartyMeResponse"];
            /** @description 지금 들어올 수 있는지 */
            joinable: boolean;
            /** @description 들어올 수 없는 이유의 오류 코드 (B101, B102, B103, B104). 들어올 수 있으면 null */
            reasonCode: string;
        };
        /** @description 개인 알림 */
        NotificationResponse: {
            /**
             * Format: int64
             * @description 알림 ID
             */
            id: number;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "SYSTEM" | "PARTY_APPLIED" | "PARTY_APPROVED" | "PARTY_REJECTED" | "PARTY_HOST_CHANGED" | "PARTY_KICKED" | "PARTY_DISSOLVED" | "PARTY_INVITED" | "GUILD_INVITED" | "GUILD_APPLIED" | "GUILD_APPROVED" | "GUILD_REJECTED" | "GUILD_KICKED" | "GUILD_ROLE_CHANGED" | "GUILD_OWNER_CHANGED" | "GUILD_DISBANDED" | "SHORTFORM_READY" | "SHORTFORM_FAILED" | "INQUIRY_ANSWERED";
            /** @description 제목 */
            title: string;
            /**
             * @description 관련 화면 경로
             * @example /notices/7
             */
            link: string;
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
            /** @description 읽었나 */
            read: boolean;
        };
        /** @description 페이징 응답 */
        PageResponseNotificationResponse: {
            /** @description 항목 */
            content: components["schemas"]["NotificationResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 안 읽은 개인 알림 수 */
        UnreadCountResponse: {
            /**
             * Format: int64
             * @description 안 읽은 수
             */
            count: number;
        };
        /** @description 브라우저 알림(웹 푸시) VAPID 공개 키 */
        PushPublicKeyResponse: {
            /** @description base64url 공개 키. 서버에서 웹 푸시를 끄면 없다 */
            publicKey?: string;
        };
        /** @description 공지 목록 항목 */
        NoticeListResponse: {
            /**
             * Format: int64
             * @description 공지 ID
             */
            id: number;
            /**
             * Format: int64
             * @description 게시 순번. 처음 게시한 공지가 1, 지운 공지는 세지 않는다
             */
            number: number;
            /** @description 제목 */
            title: string;
            /** @description 상단 고정. 화면은 번호 대신 고정 표시를 보인다 */
            pinned: boolean;
            /**
             * Format: date-time
             * @description 게시 시각
             */
            publishedAt: string;
        };
        /** @description 페이징 응답 */
        PageResponseNoticeListResponse: {
            /** @description 항목 */
            content: components["schemas"]["NoticeListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 공지 */
        NoticeResponse: {
            /**
             * Format: int64
             * @description 공지 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /** @description 본문 HTML (저장 때 걸렀다) */
            content: string;
            /** @description 상단 고정 */
            pinned: boolean;
            /**
             * Format: date-time
             * @description 게시 시각
             */
            publishedAt: string;
        };
        /** @description 새 공지 여부 */
        NoticeNewResponse: {
            /** @description 공지 목록을 마지막으로 연 뒤 게시된 공지가 있다 */
            hasNew: boolean;
        };
        /** @description 내 메뉴 */
        MyMenuResponse: {
            /**
             * Format: int64
             * @description 메뉴 ID
             */
            id: number;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /**
             * @description 화면 경로. 그룹이면 없다
             * @example /admin/codes
             */
            path?: string;
            /**
             * @description 아이콘 이름
             * @example list
             */
            icon?: string;
            /** @description moa: 들어갈 수 있는가(연결 화면의 권한이 있는가). 상위 메뉴는 하위 메뉴 중 하나라도 있으면 true */
            accessible: boolean;
            /** @description 하위 메뉴 */
            children: components["schemas"]["MyMenuResponse"][];
        };
        /** @description 회원 찾기 한 줄 */
        MemberSearchResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 닉네임 */
            nickname: string;
            /** @description 닉네임 태그 (0001~9999). 프로필이 없으면 null */
            tag: string;
            /** @description 아바타 키 */
            avatarKey: string;
        };
        /** @description 페이징 응답 */
        PageResponseMemberSearchResponse: {
            /** @description 항목 */
            content: components["schemas"]["MemberSearchResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 지금 시행 중인 버전 */
        Current: {
            /**
             * @description 버전 이름
             * @example draft
             */
            version: string;
            /**
             * Format: date
             * @description 시행일 (한국 날짜)
             * @example 2026-11-01
             */
            effectiveDate: string;
            /**
             * @description 제목
             * @example moa 개인정보처리방침
             */
            title: string;
            /** @description 장 목록 */
            sections: components["schemas"]["LegalSectionResponse"][];
        };
        /** @description 문서의 지금 버전 전문, 시행 예정 버전, 버전 목록 */
        LegalDocumentResponse: {
            /**
             * @description 문서 키
             * @example privacy
             */
            document: string;
            /** @description 지금 시행 중인 버전 전문 */
            current: components["schemas"]["Current"];
            /** @description 시행일이 가장 이른 시행 예정 버전. 없으면 null */
            upcoming?: components["schemas"]["Upcoming"];
            /** @description 버전 목록. 시행일 최근순이고 예정 버전도 든다 */
            versions: components["schemas"]["Item"][];
        };
        /** @description 문서의 장 하나 */
        LegalSectionResponse: {
            /**
             * @description 장 바로 가기 주소(#id)
             * @example retention
             */
            id: string;
            /**
             * @description 장 제목. 목차에 쓴다
             * @example 개인정보의 보유 기간
             */
            heading: string;
            /** @description 장 안의 HTML (제목 h2를 뺀 것). 문단, h3, 목록, 표, 링크 */
            html: string;
        };
        /** @description 시행 예정 버전 */
        Upcoming: {
            /**
             * @description 버전 이름
             * @example 2027-01-01
             */
            version: string;
            /**
             * Format: date
             * @description 시행일 (한국 날짜)
             * @example 2027-01-01
             */
            effectiveDate: string;
        };
        /** @description 문서 버전 하나 (예전·지금·예정) */
        LegalVersionResponse: {
            /**
             * @description 문서 키
             * @example privacy
             */
            document: string;
            /**
             * @description 버전 이름
             * @example draft
             */
            version: string;
            /**
             * Format: date
             * @description 시행일 (한국 날짜)
             * @example 2026-11-01
             */
            effectiveDate: string;
            /**
             * @description 제목
             * @example moa 개인정보처리방침
             */
            title: string;
            /** @description 장 목록 */
            sections: components["schemas"]["LegalSectionResponse"][];
            /**
             * @description 오늘 기준 상태
             * @enum {string}
             */
            state: "CURRENT" | "PAST" | "UPCOMING";
            /**
             * @description 지금 시행 중인 버전 이름
             * @example draft
             */
            currentVersion: string;
        };
        /** @description 내 문의 목록 항목 */
        MyInquiryListResponse: {
            /**
             * Format: int64
             * @description 문의 ID
             */
            id: number;
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 (꺼진 분류도 이름이 있다) */
            categoryName: string;
            /** @description 제목 */
            title: string;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "WAITING" | "ANSWERED";
            /**
             * Format: date-time
             * @description 쓴 시각
             */
            createdAt: string;
        };
        /** @description 페이징 응답 */
        PageResponseMyInquiryListResponse: {
            /** @description 항목 */
            content: components["schemas"]["MyInquiryListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 길드 요약 */
        GuildSummaryResponse: {
            /**
             * Format: int64
             * @description 길드 ID
             */
            id: number;
            /** @description 이름 */
            name: string;
            /** @description 소개 */
            description: string;
            /** @description 주 게임 코드. 없으면 null */
            gameCode: string;
            /**
             * @description 참가 방식
             * @enum {string}
             */
            joinPolicy: "OPEN" | "APPROVAL" | "INVITE_ONLY";
            /**
             * Format: int32
             * @description 길드원 수
             */
            memberCount: number;
            /**
             * Format: int32
             * @description 길드원 상한
             */
            capacity: number;
            /** @description 길드장 */
            owner: components["schemas"]["GuildUserResponse"];
            /**
             * @description 내 역할. 내 길드에서만, 아니면 null
             * @enum {string}
             */
            myRole: "OWNER" | "MANAGER" | "MEMBER";
            /**
             * Format: date-time
             * @description 만든 시각
             */
            createdAt: string;
        };
        /** @description 페이징 응답 */
        PageResponseGuildSummaryResponse: {
            /** @description 항목 */
            content: components["schemas"]["GuildSummaryResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 길드 가입 신청 (운영진이 보는 목록) */
        GuildJoinRequestResponse: {
            /**
             * Format: int64
             * @description 신청 ID
             */
            joinRequestId: number;
            /** @description 신청한 회원 */
            user: components["schemas"]["GuildUserResponse"];
            /** @description 한마디 */
            message: string;
            /**
             * Format: date-time
             * @description 신청 시각
             */
            appliedAt: string;
        };
        /** @description 길드 메시지 한 묶음 */
        GuildMessagePageResponse: {
            /** @description 메시지. 오래된 것부터 */
            items: components["schemas"]["GuildMessageResponse"][];
            /** @description 더 있는지 (before 쪽이면 더 오래된 것, after 쪽이면 더 새로운 것) */
            hasMore: boolean;
        };
        /** @description 길드 이름과 게임 */
        GuildRefResponse: {
            /**
             * Format: int64
             * @description 길드 ID
             */
            id: number;
            /** @description 이름 */
            name: string;
            /** @description 주 게임 코드. 없으면 null */
            gameCode: string;
        };
        /** @description 받은 길드 초대 */
        MyGuildInvitationResponse: {
            /**
             * Format: int64
             * @description 초대 ID
             */
            invitationId: number;
            /** @description 길드 */
            guild: components["schemas"]["GuildRefResponse"];
            /** @description 초대한 회원 */
            inviter: components["schemas"]["GuildUserResponse"];
            /**
             * Format: date-time
             * @description 받은 시각
             */
            invitedAt: string;
            /**
             * Format: date-time
             * @description 만료 시각
             */
            expiresAt: string;
        };
        /** @description 내 대기 신청 */
        MyGuildJoinRequestResponse: {
            /**
             * Format: int64
             * @description 신청 ID
             */
            joinRequestId: number;
            /** @description 길드 */
            guild: components["schemas"]["GuildRefResponse"];
            /**
             * Format: date-time
             * @description 신청 시각
             */
            appliedAt: string;
        };
        /** @description 내 길드 */
        MyGuildsResponse: {
            /** @description 속한 길드 (들어온 순) */
            guilds: components["schemas"]["GuildSummaryResponse"][];
            /** @description 대기 신청 */
            joinRequests: components["schemas"]["MyGuildJoinRequestResponse"][];
            /** @description 받은 초대 (받은 순) */
            invitations: components["schemas"]["MyGuildInvitationResponse"][];
        };
        /** @description 사용자 FAQ 항목. 펼칠 때 따로 부르지 않도록 답까지 담는다 */
        FaqPublicResponse: {
            /**
             * Format: int64
             * @description FAQ ID
             */
            id: number;
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 */
            categoryName: string;
            /** @description 질문 */
            question: string;
            /** @description 답 HTML (저장 때 걸렀다) */
            answer: string;
        };
        /** @description 고객센터 분류 (지금 고를 수 있는 항목) */
        SupportCategoryResponse: {
            /**
             * @description 항목 코드
             * @example ACCOUNT
             */
            code: string;
            /**
             * @description 이름
             * @example 계정
             */
            name: string;
        };
        /** @description moa 018: 운영 이메일 (복구·문의를 받는 주소) */
        SupportContactResponse: {
            /**
             * @description 운영 이메일. 설정이 없으면 null
             * @example help@moa.example
             */
            email?: string | null;
        };
        /** @description 이메일 가입을 쓸 수 있는지 */
        EmailSignupAvailabilityResponse: {
            /**
             * @description 메일이 꺼진 환경이면 false (FR-018)
             * @example true
             */
            emailSignupEnabled: boolean;
        };
        /** @description 탈퇴한 계정의 복구 안내 */
        RecoveryResponse: {
            /**
             * Format: date-time
             * @description 완전 삭제 예정 시각. 이때까지 복구할 수 있다
             */
            purgeAt: string;
        };
        /** @description 설정된 소셜 로그인 제공자 */
        OAuthProvidersResponse: {
            /**
             * @description 제공자 경로 값. 설정이 없으면 빈 배열
             * @example [
             *       "google"
             *     ]
             */
            providers: string[];
        };
        /** @description 연동 대기. 연동할 계정과 제공자, 본인 확인 방법 */
        SocialLinkPendingResponse: {
            /**
             * @description 제공자
             * @example GOOGLE
             * @enum {string}
             */
            provider: "GOOGLE" | "NAVER";
            /**
             * @description 연동할 계정의 로그인 아이디. 비밀번호 연동(PASSWORD)만, 코드 연동은 null
             * @example moa_user
             */
            loginId?: string;
            /**
             * @description 본인 확인 방법. PASSWORD: 그 계정 비밀번호(010), CODE: 이메일 코드로 이미 확인함(022)
             * @example PASSWORD
             * @enum {string}
             */
            method: "PASSWORD" | "CODE";
            /**
             * @description 연동할 계정의 닉네임. 코드 연동만
             * @example 모아킴
             */
            nickname?: string;
            /**
             * @description 연동할 계정의 닉네임 태그. 코드 연동만
             * @example 0421
             */
            tag?: string;
        };
        /** @description 소셜 이메일 확인 대기 */
        SocialEmailPendingResponse: {
            /**
             * @description 제공자가 준 이메일(코드를 보낼 곳)
             * @example kim@example.com
             */
            email: string;
            /**
             * @description 제공자
             * @example NAVER
             * @enum {string}
             */
            provider: "GOOGLE" | "NAVER";
            /**
             * @description 이미 코드를 맞힌 가입 대기가 있으면 SIGN_UP(닉네임 화면으로). 아니면 null
             * @example SIGN_UP
             * @enum {string}
             */
            next?: "SIGN_UP" | "LINK";
        };
        /** @description 사용자 검색 조건. 모두 선택 */
        UserSearchRequest: {
            /**
             * @description 아이디나 이름에 들어 있는 글자
             * @example hong
             */
            keyword?: string;
            /**
             * @description 시스템 역할
             * @example USER
             * @enum {string}
             */
            role?: "USER" | "ADMIN";
            /** @description 잠김 여부 */
            locked?: boolean;
            /** @description moa 018: true면 파기 예정 계정(스스로 탈퇴했거나 관리자가 지움, 파기 전)만 본다 */
            deleted?: boolean;
            /** @description moa 021: true면 지금 정지 중인 계정만 본다 */
            suspended?: boolean;
            /**
             * @description moa 018 US6: deleted=true일 때 상태 거르기. WITHDRAWAL 탈퇴 예정, DELETION 삭제 예정(지운 관리자 계정 포함). 없으면 모두
             * @enum {string}
             */
            pending?: "WITHDRAWAL" | "DELETION";
        };
        /** @description 페이징 응답 */
        PageResponseUserAdminResponse: {
            /** @description 항목 */
            content: components["schemas"]["UserAdminResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 관리자 */
        AdminRef: {
            /**
             * Format: int64
             * @description 관리자 ID
             */
            id: number;
            /** @description 이름. 그 계정을 읽을 수 없으면 null */
            name?: string;
        };
        /** @description 정지가 끝난 방법 */
        End: {
            /**
             * @description RELEASED(관리자 해제)·REPLACED(바뀜)·EXPIRED(기간 끝남, 읽을 때 정함)
             * @enum {string}
             */
            type: "RELEASED" | "REPLACED" | "EXPIRED";
            /**
             * Format: date-time
             * @description 끝난 시각
             */
            at?: string;
            /** @description 끝낸 관리자. 기간이 끝났으면 null */
            by?: components["schemas"]["AdminRef"];
        };
        /** @description 페이징 응답 */
        PageResponseUserSuspensionHistoryResponse: {
            /** @description 항목 */
            content: components["schemas"]["UserSuspensionHistoryResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description moa 021: 정지 이력 */
        UserSuspensionHistoryResponse: {
            /**
             * Format: int64
             * @description 이력 ID
             */
            id: number;
            /**
             * @description 정지 종류
             * @enum {string}
             */
            type: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * @description 정지 기간
             * @enum {string}
             */
            period: "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT";
            /**
             * Format: date-time
             * @description 시작 시각
             */
            startedAt: string;
            /**
             * Format: date-time
             * @description 끝 시각. 영구면 null
             */
            endsAt?: string;
            /** @description 사유 */
            reason: string;
            /** @description 정지한 관리자 */
            suspendedBy: components["schemas"]["AdminRef"];
            /** @description 끝. 지금 걸린 정지면 null */
            end?: components["schemas"]["End"];
        };
        LoginFailureResponse: {
            /**
             * Format: date-time
             * @description 로그인 실패 잠금이 풀리는 시각 (시간대 포함). 잠기지 않았으면 없다
             */
            lockedUntil?: string;
        };
        /** @description 권한 */
        ScreenPermission: {
            /**
             * @description 권한 키
             * @example CODE_MANAGE
             */
            key: string;
            /**
             * @description 권한 이름
             * @example 공통코드 관리
             */
            name: string;
        };
        /** @description 연결 화면 (메뉴에 걸 수 있는 화면) */
        ScreenResponse: {
            /**
             * @description 연결 화면 키
             * @example ADMIN_CODES
             */
            key: string;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /**
             * @description 화면 경로
             * @example /admin/codes
             */
            path: string;
            /**
             * @description 대상 (ADMIN 관리 셸, USER 사용자 셸)
             * @example ADMIN
             * @enum {string}
             */
            audience: "ADMIN" | "USER";
            /** @description 관리 연결 화면의 권한. 사용자 연결 화면은 없다 */
            permission?: components["schemas"]["ScreenPermission"];
            /** @description 로그인이 필요한가. 관리 연결 화면은 언제나 true */
            signInRequired: boolean;
        };
        /** @description 페이징 응답 */
        PageResponseRoleMemberResponse: {
            /** @description 항목 */
            content: components["schemas"]["RoleMemberResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description moa: 역할 구성원의 한 줄 (specs/003-admin-roles FR-006). 관리자 계정만 보인다 */
        RoleMemberResponse: {
            /**
             * Format: int64
             * @description 사용자 ID
             */
            id: number;
            /**
             * @description 아이디
             * @example operator
             */
            loginId: string;
            /**
             * @description 이름
             * @example 김운영
             */
            name: string;
            /** @description 최고 관리자 역할을 가졌나. 다른 역할은 받지 않는다 */
            superAdmin: boolean;
            /** @description 이 역할의 구성원인가 */
            member: boolean;
        };
        /** @description 관리 메뉴 */
        Node: {
            /**
             * Format: int64
             * @description 메뉴 ID
             */
            menuId: number;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /** @description 사용 여부 */
            enabled: boolean;
            /** @description 화면 메뉴의 권한. 묶음 메뉴는 없다 */
            permission?: components["schemas"]["PermissionRef"];
            /** @description 묶음 메뉴의 하위 메뉴 */
            children: components["schemas"]["Node"][];
        };
        /** @description 권한 */
        PermissionRef: {
            /**
             * @description 권한 키
             * @example CODE_MANAGE
             */
            key: string;
            /**
             * @description 권한 이름
             * @example 공통코드 관리
             */
            name: string;
        };
        /** @description moa: 역할 창에서 권한을 고르는 트리 (specs/003-admin-roles FR-004) */
        PermissionTreeResponse: {
            /** @description 관리 메뉴 트리. 메뉴 관리와 같은 순서·묶음이고 꺼진 메뉴도 들어 있다 */
            menus: components["schemas"]["Node"][];
            /** @description 어느 관리 메뉴도 가리키지 않는 관리 연결 화면 */
            unlisted: components["schemas"]["Unlisted"][];
        };
        /** @description 메뉴에 없는 관리 연결 화면 */
        Unlisted: {
            /**
             * @description 연결 화면 키
             * @example ADMIN_CODES
             */
            screenKey: string;
            /**
             * @description 이름
             * @example 코드 관리
             */
            name: string;
            /** @description 권한 */
            permission: components["schemas"]["PermissionRef"];
        };
        /** @description 파기 이력 검색 조건 */
        PurgeLogSearchRequest: {
            /**
             * @description 대상 종류. 없으면 전체
             * @enum {string}
             */
            target?: "LOGIN_HISTORY" | "NOTIFICATION" | "REFRESH_TOKEN" | "RICH_TEXT_IMAGE" | "MEMBER" | "INQUIRY" | "EMAIL_VERIFICATION" | "LOGIN_FAILURE" | "ADMIN_ACTION_HISTORY";
            /**
             * Format: date
             * @description 시작일 (포함)
             * @example 2026-11-01
             */
            from?: string;
            /**
             * Format: date
             * @description 종료일 (포함, 그날 끝까지). from보다 이르면 V001
             * @example 2026-11-30
             */
            to?: string;
        };
        /** @description 페이징 응답 */
        PageResponsePurgeLogListResponse: {
            /** @description 항목 */
            content: components["schemas"]["PurgeLogListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 파기 이력 */
        PurgeLogListResponse: {
            /**
             * Format: int64
             * @description 파기 이력 ID
             */
            id: number;
            /**
             * Format: date-time
             * @description 파기 일시 (시간대 포함)
             */
            createdAt: string;
            /**
             * @description 대상 종류
             * @enum {string}
             */
            target: "LOGIN_HISTORY" | "NOTIFICATION" | "REFRESH_TOKEN" | "RICH_TEXT_IMAGE" | "MEMBER" | "INQUIRY" | "EMAIL_VERIFICATION" | "LOGIN_FAILURE" | "ADMIN_ACTION_HISTORY";
            /**
             * @description 방법
             * @enum {string}
             */
            method: "ROW_DELETE" | "COLUMN_ERASE";
            /**
             * Format: int32
             * @description 건수
             * @example 3
             */
            count: number;
            /**
             * @description 처리자
             * @enum {string}
             */
            actor: "SCHEDULER" | "PERSON";
        };
        /** @description 팝업 관리 검색 조건. 모두 선택 */
        PopupSearchRequest: {
            /**
             * @description 제목에 들어 있는 글자
             * @example 시즌
             */
            keyword?: string;
            /**
             * @description 상태. 비면 끝난 것만 빼고, ALL이면 모두
             * @enum {string}
             */
            status?: "SCHEDULED" | "ACTIVE" | "ENDED" | "DISABLED" | "ALL";
        };
        /** @description 페이징 응답 */
        PageResponsePopupAdminListResponse: {
            /** @description 항목 */
            content: components["schemas"]["PopupAdminListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 팝업 관리 목록 항목 */
        PopupAdminListResponse: {
            /**
             * Format: int64
             * @description 팝업 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /**
             * Format: date-time
             * @description 노출 시작 일시
             */
            startsAt: string;
            /**
             * Format: date-time
             * @description 노출 끝 일시. 없으면 끌 때까지
             */
            endsAt?: string;
            /**
             * Format: int32
             * @description 순서
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "SCHEDULED" | "ACTIVE" | "ENDED" | "DISABLED";
        };
        /** @description 권한 (코드에 등록된 것) */
        PermissionResponse: {
            /**
             * @description 권한 키
             * @example CODE_MANAGE
             */
            key: string;
            /**
             * @description 이름
             * @example 공통코드 관리
             */
            name: string;
            /**
             * @description 화면에서 묶을 이름
             * @example 공통코드
             */
            group: string;
        };
        /** @description 공지 관리 검색 조건. 모두 선택 */
        NoticeSearchRequest: {
            /**
             * @description 제목에 들어 있는 글자
             * @example 점검
             */
            keyword?: string;
            /**
             * @description 상태
             * @enum {string}
             */
            status?: "DRAFT" | "PUBLISHED";
        };
        /** @description 공지 관리 목록 항목 */
        NoticeAdminListResponse: {
            /**
             * Format: int64
             * @description 공지 ID
             */
            id: number;
            /** @description 제목 */
            title: string;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "DRAFT" | "PUBLISHED";
            /** @description 상단 고정 */
            pinned: boolean;
            /**
             * Format: date-time
             * @description 게시 시각. 임시 저장이면 없다
             */
            publishedAt?: string;
            /**
             * Format: date-time
             * @description 고친 시각
             */
            updatedAt: string;
        };
        /** @description 페이징 응답 */
        PageResponseNoticeAdminListResponse: {
            /** @description 항목 */
            content: components["schemas"]["NoticeAdminListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 접속 이력 검색 조건 */
        LoginHistorySearchRequest: {
            /**
             * Format: int64
             * @description 사용자 ID. 그 사용자의 성공한 로그인만 (실패 이력에는 사용자 ID가 없다)
             */
            userId?: number;
            /**
             * @description 입력한 아이디. 정확히 일치
             * @example kim
             */
            loginId?: string;
            /** @description true면 성공만, false면 실패만. 없으면 전체 */
            success?: boolean;
            /**
             * Format: date
             * @description 시작일 (포함)
             * @example 2026-11-01
             */
            from?: string;
            /**
             * Format: date
             * @description 종료일 (포함, 그날 끝까지). from보다 이르면 V001
             * @example 2026-11-30
             */
            to?: string;
        };
        /** @description 접속 이력 */
        LoginHistoryListResponse: {
            /**
             * Format: int64
             * @description 이력 ID
             */
            id: number;
            /**
             * Format: int64
             * @description 사용자 ID. 실패하면 없다
             */
            userId?: number;
            /** @description 입력한 아이디 */
            loginId: string;
            /** @description 성공 여부 */
            success: boolean;
            /**
             * @description 실패 코드
             * @example A006
             */
            failureCode?: string;
            /** @description 접속 IP */
            ip?: string;
            /**
             * @description 기기 종류
             * @example PC
             */
            deviceType: string;
            /**
             * @description OS
             * @example Windows
             */
            os: string;
            /**
             * @description 브라우저
             * @example Chrome
             */
            browser: string;
            /**
             * Format: date-time
             * @description 시각 (시간대 포함)
             */
            createdAt: string;
        };
        /** @description 페이징 응답 */
        PageResponseLoginHistoryListResponse: {
            /** @description 항목 */
            content: components["schemas"]["LoginHistoryListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 문의 관리 검색 조건. 모두 선택이고 함께 주면 AND */
        InquirySearchRequest: {
            /**
             * @description 상태. 비면 답변 대기, ALL이면 모두
             * @enum {string}
             */
            status?: "WAITING" | "ANSWERED" | "ALL";
            /**
             * @description 분류 코드
             * @example ACCOUNT
             */
            categoryCode?: string;
            /**
             * Format: date
             * @description 쓴 날짜 시작 (포함)
             * @example 2026-11-01
             */
            from?: string;
            /**
             * Format: date
             * @description 쓴 날짜 끝 (포함, 그날 끝까지). from보다 이르면 V001
             * @example 2026-11-30
             */
            to?: string;
            /**
             * @description 제목, 작성자 아이디·이름에 들어 있는 글자
             * @example 로그인
             */
            keyword?: string;
        };
        /** @description 문의 관리 목록 항목 */
        InquiryAdminListResponse: {
            /**
             * Format: int64
             * @description 문의 ID
             */
            id: number;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "WAITING" | "ANSWERED";
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 */
            categoryName: string;
            /** @description 제목 */
            title: string;
            /** @description 쓴 회원 */
            author?: components["schemas"]["InquiryAuthorResponse"];
            /**
             * Format: date-time
             * @description 쓴 시각
             */
            createdAt: string;
            /**
             * Format: date-time
             * @description 답변 시각
             */
            answeredAt?: string;
        };
        /** @description 문의를 쓴 회원 */
        InquiryAuthorResponse: {
            /**
             * Format: int64
             * @description 회원 ID
             */
            userId: number;
            /** @description 아이디. 회원 행이 없으면 없다 */
            loginId?: string;
            /** @description 이름. 회원 행이 없으면 없다 */
            name?: string;
        };
        /** @description 페이징 응답 */
        PageResponseInquiryAdminListResponse: {
            /** @description 항목 */
            content: components["schemas"]["InquiryAdminListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 문의 (관리) */
        InquiryAdminResponse: {
            /**
             * Format: int64
             * @description 문의 ID
             */
            id: number;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "WAITING" | "ANSWERED";
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 */
            categoryName: string;
            /** @description 제목 */
            title: string;
            /** @description 내용 (서식 없는 글) */
            content: string;
            /** @description 첨부 이미지 주소 */
            imageUrls: string[];
            /** @description 쓴 회원 */
            author?: components["schemas"]["InquiryAuthorResponse"];
            /**
             * Format: date-time
             * @description 쓴 시각
             */
            createdAt: string;
            /** @description 답변 HTML. 답변 대기면 없다 */
            answer?: string;
            /**
             * Format: date-time
             * @description 처음 답변한 시각
             */
            answeredAt?: string;
            /** @description 처음 답변한 관리자 이름 */
            answeredByName?: string;
            /** @description 답변할 수 있는지 (탈퇴한 회원의 문의는 아니다, US5) */
            answerable: boolean;
        };
        ForbiddenWordSearchRequest: {
            /** @description 키워드 글자 포함 (대소문자 구별 없음) */
            keyword?: string;
            /**
             * @description 종류
             * @enum {string}
             */
            type?: "PROFANITY" | "RESERVED" | "EXCEPTION";
            /**
             * @description 처리 방식
             * @enum {string}
             */
            action?: "BLOCK" | "MASK";
        };
        /** @description 페이징 응답 */
        PageResponseForbiddenWordResponse: {
            /** @description 항목 */
            content: components["schemas"]["ForbiddenWordResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description FAQ 관리 검색 조건. 모두 선택 */
        FaqSearchRequest: {
            /**
             * @description 분류 코드
             * @example ACCOUNT
             */
            categoryCode?: string;
            /** @description 켜짐. 비면 모두 */
            enabled?: boolean;
            /**
             * @description 질문에 들어 있는 글자
             * @example 비밀번호
             */
            keyword?: string;
        };
        /** @description FAQ 관리 목록 항목 */
        FaqAdminListResponse: {
            /**
             * Format: int64
             * @description FAQ ID
             */
            id: number;
            /** @description 분류 코드 */
            categoryCode: string;
            /** @description 분류 이름 (꺼진 분류도 이름이 있다) */
            categoryName: string;
            /** @description 질문 */
            question: string;
            /**
             * Format: int32
             * @description 순서
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
            /**
             * Format: date-time
             * @description 고친 시각
             */
            updatedAt: string;
        };
        /** @description moa: 공통코드 트리 표의 그룹 하나 (specs/004-admin-codes FR-005) */
        CodeGroupTreeResponse: {
            /**
             * @description 그룹 코드
             * @example GAME_GENRE
             */
            groupCode: string;
            /**
             * @description 이름
             * @example 게임 장르
             */
            name: string;
            /** @description 설명 */
            description?: string;
            /** @description 사용 여부. false면 화면용 목록이 빈 목록이다 */
            enabled: boolean;
            /** @description 항목 (사용 안 함 포함, 정렬 순서대로) */
            codes: components["schemas"]["CodeListResponse"][];
        };
        /** @description 배너 관리 검색 조건. 모두 선택 */
        BannerSearchRequest: {
            /**
             * @description 이름에 들어 있는 글자
             * @example 윈터
             */
            keyword?: string;
            /**
             * @description 상태. 비면 끝난 것만 빼고, ALL이면 모두
             * @enum {string}
             */
            status?: "SCHEDULED" | "ACTIVE" | "ENDED" | "DISABLED" | "ALL";
        };
        /** @description 배너 관리 목록 항목 */
        BannerAdminListResponse: {
            /**
             * Format: int64
             * @description 배너 ID
             */
            id: number;
            /** @description 이름 */
            name: string;
            /** @description 넓은 화면 이미지 주소 */
            wideImageUrl: string;
            /**
             * Format: date-time
             * @description 노출 시작 일시
             */
            startsAt: string;
            /**
             * Format: date-time
             * @description 노출 끝 일시. 없으면 끌 때까지
             */
            endsAt?: string;
            /**
             * Format: int32
             * @description 순서
             */
            sortOrder: number;
            /** @description 켜짐 */
            enabled: boolean;
            /**
             * @description 상태
             * @enum {string}
             */
            status: "SCHEDULED" | "ACTIVE" | "ENDED" | "DISABLED";
        };
        /** @description 페이징 응답 */
        PageResponseBannerAdminListResponse: {
            /** @description 항목 */
            content: components["schemas"]["BannerAdminListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 작업 이력 검색 조건 */
        AdminActionHistorySearchRequest: {
            /**
             * Format: date
             * @description 시작일 (포함)
             * @example 2026-12-01
             */
            from?: string;
            /**
             * Format: date
             * @description 종료일 (포함, 그날 끝까지). from보다 이르면 V001
             * @example 2026-12-31
             */
            to?: string;
            /**
             * @description 작업 종류. 없으면 전체
             * @enum {string}
             */
            actionType?: "SUSPEND" | "SUSPENSION_CHANGE" | "SUSPENSION_RELEASE" | "ADMIN_DELETE" | "RESTORE" | "LOCK" | "UNLOCK" | "LOGIN_FAILURE_UNLOCK" | "WITHDRAWAL_REQUEST" | "WITHDRAWAL_CANCEL" | "FORBIDDEN_WORD_CREATE" | "FORBIDDEN_WORD_UPDATE" | "FORBIDDEN_WORD_DELETE" | "FORBIDDEN_WORD_BULK_CREATE" | "HISTORY_EXPORT";
            /** @description 작업 때 작업자 아이디 (정확히 같음) */
            actorLoginId?: string;
            /** @description 작업 때 대상 아이디 (정확히 같음) */
            targetLoginId?: string;
            /**
             * Format: int64
             * @description 대상 계정 ID (사용자 관리 드로어 링크)
             */
            targetUserId?: number;
        };
        /** @description 작업자 */
        Actor: {
            /**
             * Format: int64
             * @description 작업자 계정 ID
             */
            userId: number;
            /** @description 작업 때 아이디. 계정 파기로 지웠으면 null */
            loginId?: string;
        };
        /** @description 작업 이력 */
        AdminActionHistoryListResponse: {
            /**
             * Format: int64
             * @description 작업 이력 ID
             */
            id: number;
            /**
             * Format: date-time
             * @description 작업 시각 (시간대 포함)
             */
            createdAt: string;
            /**
             * @description 작업 종류
             * @enum {string}
             */
            actionType: "SUSPEND" | "SUSPENSION_CHANGE" | "SUSPENSION_RELEASE" | "ADMIN_DELETE" | "RESTORE" | "LOCK" | "UNLOCK" | "LOGIN_FAILURE_UNLOCK" | "WITHDRAWAL_REQUEST" | "WITHDRAWAL_CANCEL" | "FORBIDDEN_WORD_CREATE" | "FORBIDDEN_WORD_UPDATE" | "FORBIDDEN_WORD_DELETE" | "FORBIDDEN_WORD_BULK_CREATE" | "HISTORY_EXPORT";
            /** @description 작업자 */
            actor: components["schemas"]["Actor"];
            /** @description 대상 계정. 대상 계정이 없는 작업(금칙어)은 null */
            target?: components["schemas"]["Target"];
            /** @description 사유. 사유 없는 작업이거나 계정 파기로 지웠으면 null */
            reason?: string;
            /** @description 세부. 작업 종류마다 쓰는 칸이 다르다 */
            details: components["schemas"]["Details"];
            /** @description 금칙어 세부 (specs/025). 다른 작업이면 null */
            forbiddenWord?: components["schemas"]["ForbiddenWord"];
            /** @description 이력 내려받기 세부 (specs/026). 다른 작업이면 null */
            historyExport?: components["schemas"]["HistoryExport"];
        };
        /** @description 내려받을 때의 검색 조건 */
        Conditions: {
            /**
             * Format: date
             * @description 시작일
             */
            from?: string;
            /**
             * Format: date
             * @description 종료일
             */
            to?: string;
            /**
             * @description 작업 종류 (작업 이력)
             * @enum {string}
             */
            actionType?: "SUSPEND" | "SUSPENSION_CHANGE" | "SUSPENSION_RELEASE" | "ADMIN_DELETE" | "RESTORE" | "LOCK" | "UNLOCK" | "LOGIN_FAILURE_UNLOCK" | "WITHDRAWAL_REQUEST" | "WITHDRAWAL_CANCEL" | "FORBIDDEN_WORD_CREATE" | "FORBIDDEN_WORD_UPDATE" | "FORBIDDEN_WORD_DELETE" | "FORBIDDEN_WORD_BULK_CREATE" | "HISTORY_EXPORT";
            /** @description 작업자 아이디 (작업 이력) */
            actorLoginId?: string;
            /** @description 대상 아이디 (작업 이력) */
            targetLoginId?: string;
            /**
             * Format: int64
             * @description 대상 계정 ID (작업 이력)
             */
            targetUserId?: number;
            /** @description 결과. true 성공, false 실패 (접속 이력) */
            success?: boolean;
            /** @description 아이디 (접속 이력) */
            loginId?: string;
            /**
             * Format: int64
             * @description 사용자 ID (접속 이력)
             */
            userId?: number;
            /**
             * @description 대상 종류 (파기 이력)
             * @enum {string}
             */
            target?: "LOGIN_HISTORY" | "NOTIFICATION" | "REFRESH_TOKEN" | "RICH_TEXT_IMAGE" | "MEMBER" | "INQUIRY" | "EMAIL_VERIFICATION" | "LOGIN_FAILURE" | "ADMIN_ACTION_HISTORY";
        };
        /** @description 세부 */
        Details: {
            /**
             * @description 정지 종류 (정지, 정지 변경, 정지 해제)
             * @enum {string}
             */
            suspensionType?: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * @description 정지 기간 (정지, 정지 변경, 정지 해제)
             * @enum {string}
             */
            suspensionPeriod?: "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT";
            /**
             * Format: date-time
             * @description 정지 끝 시각 (정지, 정지 변경. 영구면 null)
             */
            suspensionEndsAt?: string;
            /**
             * @description 바뀌기 전 정지 종류 (정지 변경)
             * @enum {string}
             */
            previousSuspensionType?: "READ_ONLY" | "ACCESS_BLOCKED";
            /**
             * @description 바뀌기 전 정지 기간 (정지 변경)
             * @enum {string}
             */
            previousSuspensionPeriod?: "DAYS_1" | "DAYS_3" | "DAYS_7" | "DAYS_30" | "PERMANENT";
            /**
             * @description 복구 때 잠금 처리 (복구)
             * @enum {string}
             */
            restoreLock?: "NONE" | "UNLOCKED" | "KEPT";
        };
        /** @description 금칙어 세부 */
        ForbiddenWord: {
            /** @description 키워드 (추가·수정은 바뀐 뒤, 삭제는 지운 것. 일괄 등록은 null) */
            keyword?: string;
            /**
             * @description 종류
             * @enum {string}
             */
            type: "PROFANITY" | "RESERVED" | "EXCEPTION";
            /**
             * @description 처리 방식 (예외 단어는 null)
             * @enum {string}
             */
            action?: "BLOCK" | "MASK";
            /** @description 바뀌기 전 키워드 (수정) */
            previousKeyword?: string;
            /**
             * @description 바뀌기 전 종류 (수정)
             * @enum {string}
             */
            previousType?: "PROFANITY" | "RESERVED" | "EXCEPTION";
            /**
             * @description 바뀌기 전 처리 방식 (수정)
             * @enum {string}
             */
            previousAction?: "BLOCK" | "MASK";
            /**
             * Format: int32
             * @description 등록한 수 (일괄 등록)
             */
            bulkCreatedCount?: number;
            /**
             * Format: int32
             * @description 건너뛴 수 (일괄 등록)
             */
            bulkSkippedCount?: number;
        };
        /** @description 이력 내려받기 세부 */
        HistoryExport: {
            /**
             * @description 내려받은 이력
             * @enum {string}
             */
            history: "ACTION_HISTORY" | "LOGIN_HISTORY" | "PURGE_LOG";
            /**
             * @description 형식
             * @enum {string}
             */
            format: "XLSX" | "PDF";
            /** @description 내려받을 때의 검색 조건. 쓰지 않은 조건은 null */
            conditions: components["schemas"]["Conditions"];
            /**
             * Format: int32
             * @description 파일에 쓴 줄 수 (0 포함)
             */
            rowCount: number;
        };
        /** @description 페이징 응답 */
        PageResponseAdminActionHistoryListResponse: {
            /** @description 항목 */
            content: components["schemas"]["AdminActionHistoryListResponse"][];
            /**
             * Format: int32
             * @description 페이지 번호 (0부터)
             */
            page: number;
            /**
             * Format: int32
             * @description 페이지 크기
             */
            size: number;
            /**
             * Format: int64
             * @description 전체 항목 수
             */
            totalElements: number;
            /**
             * Format: int32
             * @description 전체 페이지 수
             */
            totalPages: number;
        };
        /** @description 대상 계정 */
        Target: {
            /**
             * Format: int64
             * @description 대상 계정 ID
             */
            userId: number;
            /** @description 작업 때 아이디. 계정 파기로 지웠으면 null */
            loginId?: string;
            /** @description 작업 때 닉네임. 프로필이 없거나 계정 파기로 지웠으면 null */
            nickname?: string;
            /** @description 작업 때 닉네임 태그. 프로필이 없거나 계정 파기로 지웠으면 null */
            nicknameTag?: string;
        };
        /** @description moa: 사용자 지우기 사유 */
        UserDeleteRequest: {
            /**
             * @description 삭제 사유. 앞뒤 공백을 뺀 2~200자. 회원 알림 메일에 들어간다
             * @example 운영 정책 위반
             */
            reason: string;
        };
    };
    responses: never;
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    getMyProfile: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ProfileGetResponse"];
                };
            };
        };
    };
    saveProfile: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ProfileSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ProfileGetResponse"];
                };
            };
        };
    };
    changePassword: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PasswordChangeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeNickname: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NicknameChangeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NicknameChangeResponse"];
                };
            };
        };
    };
    get: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformResponse"];
                };
            };
        };
    };
    modify: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ShortformRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformResponse"];
                };
            };
        };
    };
    delete: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    like: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformLikeResponse"];
                };
            };
        };
    };
    unlike: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformLikeResponse"];
                };
            };
        };
    };
    get_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    modify_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PartyModifyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    dissolve: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeJoinPolicy: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PartyJoinPolicyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    read: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    readAll: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    markSeen: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    modify_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    disband: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeRole: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                userId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildRoleRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    rename: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                channelId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildChannelRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildChannelResponse"];
                };
            };
        };
    };
    delete_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                channelId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getRolesOfUser: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleResponse"][];
                };
            };
        };
    };
    replaceRolesOfUser: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                userId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserRoleReplaceRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserAdminResponse"];
                };
            };
        };
    };
    rename_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserRenameRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserAdminResponse"];
                };
            };
        };
    };
    delete_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserDeleteRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    changeRole_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserRoleChangeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserAdminResponse"];
                };
            };
        };
    };
    lock: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    unlock: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getRole: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleResponse"];
                };
            };
        };
    };
    modify_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoleModifyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleResponse"];
                };
            };
        };
    };
    delete_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get_4: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PopupAdminResponse"];
                };
            };
        };
    };
    modify_4: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PopupSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PopupAdminResponse"];
                };
            };
        };
    };
    delete_4: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    setEnabled: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PopupEnabledRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get_5: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeAdminResponse"];
                };
            };
        };
    };
    modify_5: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NoticeModifyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeAdminResponse"];
                };
            };
        };
    };
    delete_5: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    pin: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NoticePinRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeAdminResponse"];
                };
            };
        };
    };
    modify_6: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MenuModifyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MenuTreeResponse"];
                };
            };
        };
    };
    delete_6: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    reorder: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MenuOrderRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    setEnabled_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MenuEnabledRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    answer: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["InquiryAnswerRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    update: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ForbiddenWordSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ForbiddenWordResponse"];
                };
            };
        };
    };
    delete_7: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get_6: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["FaqAdminResponse"];
                };
            };
        };
    };
    modify_7: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["FaqSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["FaqAdminResponse"];
                };
            };
        };
    };
    delete_8: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    setEnabled_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["FaqEnabledRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    modifyGroup: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeGroupModifyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeGroupListResponse"];
                };
            };
        };
    };
    modifyCode: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeModifyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeListResponse"];
                };
            };
        };
    };
    deleteCode: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    reorder_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeOrderRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    setEnabled_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeEnabledRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    reorderGroups: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeGroupOrderRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    get_7: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["BannerAdminResponse"];
                };
            };
        };
    };
    modify_8: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BannerSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["BannerAdminResponse"];
                };
            };
        };
    };
    delete_9: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    setEnabled_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BannerEnabledRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    withdraw: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["WithdrawalRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["WithdrawalResponse"];
                };
            };
        };
    };
    start: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 이동할 주소 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SocialConnectStartResponse"];
                };
            };
            /** @description A010 관리자·운영자 */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B001 그 제공자가 이미 연결됨 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    complete: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 연결 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SocialAccountsResponse"];
                };
            };
            /** @description A009 연결 대기가 없거나 시작한 회원이 아님 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A012 다른 회원에 연결됨, A015 이메일을 다른 회원이 씀, B001 이미 연결 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    list: {
        parameters: {
            query?: {
                tab?: "LATEST" | "POPULAR";
                gameCode?: string;
                positionCode?: string;
                cursor?: string;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformSliceResponse"];
                };
            };
        };
    };
    upload: {
        parameters: {
            query?: {
                gameCode?: string;
                positionCode?: string;
                description?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: {
            content: {
                "multipart/form-data": {
                    /** Format: binary */
                    file: string;
                };
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformResponse"];
                };
            };
        };
    };
    view: {
        parameters: {
            query?: never;
            header?: {
                "X-Viewer-Key"?: string;
            };
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    upload_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: {
            content: {
                "multipart/form-data": {
                    /** Format: binary */
                    file: string;
                };
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RichTextImageUploadResponse"];
                };
            };
        };
    };
    getPage: {
        parameters: {
            query?: {
                gameCode?: string;
                modeCode?: string;
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponsePartyListResponse"];
                };
            };
        };
    };
    create: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PartyCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    reopen: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    getPage_1: {
        parameters: {
            query?: {
                before?: number;
                after?: number;
                size?: number;
            };
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyMessagePageResponse"];
                };
            };
        };
    };
    send: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PartyMessageCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyMessageResponse"];
                };
            };
        };
    };
    join: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["PartyMemberCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    getPending: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyJoinRequestListResponse"][];
                };
            };
        };
    };
    apply: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["PartyJoinRequestCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyJoinRequestCreateResponse"];
                };
            };
        };
    };
    reject: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                joinRequestId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    approve: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                joinRequestId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    regenerateInviteCode: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyInviteResponse"];
                };
            };
        };
    };
    invite: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PartyInvitationCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyInvitationCreatedResponse"];
                };
            };
        };
    };
    close: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    joinByInvite: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["PartyMemberCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    decline: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                invitationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    accept: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                invitationId: number;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["PartyMemberCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    subscribe: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PushSubscriptionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    unsubscribe: {
        parameters: {
            query: {
                endpoint: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    create_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["InquiryCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyInquiryResponse"];
                };
            };
        };
    };
    search: {
        parameters: {
            query?: {
                name?: string;
                gameCode?: string;
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseGuildSummaryResponse"];
                };
            };
        };
    };
    create_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    transferOwner: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildOwnerRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    join_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    list_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildJoinRequestResponse"][];
                };
            };
        };
    };
    apply_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildJoinRequestCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildJoinRequestCreatedResponse"];
                };
            };
        };
    };
    reject_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                requestId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    approve_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                requestId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    invite_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildInvitationCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildInvitationCreatedResponse"];
                };
            };
        };
    };
    create_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildChannelRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildChannelResponse"];
                };
            };
        };
    };
    getPage_2: {
        parameters: {
            query?: {
                before?: number;
                after?: number;
                size?: number;
            };
            header?: never;
            path: {
                id: number;
                channelId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildMessagePageResponse"];
                };
            };
        };
    };
    send_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                channelId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GuildMessageCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildMessageResponse"];
                };
            };
        };
    };
    decline_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                invitationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    accept_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                invitationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuildDetailResponse"];
                };
            };
        };
    };
    refresh: {
        parameters: {
            query?: never;
            header?: {
                /** @description 앱이면 app. 리프레시 토큰을 본문으로 주고받는다 */
                "X-Client-Type"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["AuthRefreshRequest"];
            };
        };
        responses: {
            /** @description 재발급 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description A003 무효·만료, A004 재사용 감지 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    signUp: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailSignUpRequest"];
            };
        };
        responses: {
            /** @description 가입·로그인 성공 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description V001 칸 오류(fieldErrors), A017 약관 미동의·버전 다름 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A502 쿠키 없음·인증 시간 지남·이미 씀 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B508 이미 쓰는 아이디, B506 그사이 이메일이 쓰임, B201 닉네임 태그가 다 참 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    requestCode: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailCodeRequest"];
            };
        };
        responses: {
            /** @description 요청 받음 */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["EmailCodeResponse"];
                };
            };
            /** @description V001 이메일 형식 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A504 메일이 꺼진 환경 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B504 다시 받기 간격 안(details.retryAfterSeconds), B505 1시간 한도 */
            429: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    verifyCode: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailCodeVerifyRequest"];
            };
        };
        responses: {
            /** @description 인증됨 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SignUpEmailVerifiedResponse"];
                };
            };
            /** @description V001 형식, B501 코드가 맞지 않음(details.remainingAttempts), B502 만료, B503 여러 번 틀림 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A504 메일이 꺼진 환경 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B506 그사이 회원 이메일로 쓰임, B507 그사이 다른 방식으로 쓰이고 더할 수 없음 (US5-AC5) */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    addCredentials: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailCredentialsRequest"];
            };
        };
        responses: {
            /** @description 더하고 로그인함 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description V001 칸 오류(fieldErrors) */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A502 쿠키 없음·인증 시간 지남·이미 씀·더하기 쿠키가 아님, 그사이 더할 수 없게 됨 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B508 이미 쓰는 아이디, B202 닉네임 변경 간격이 남음, B201 그 닉네임의 태그가 다 참 (닉네임을 새로 정할 때, 2026-12-12) */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    getRecovery: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RecoveryResponse"];
                };
            };
        };
    };
    recover: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
        };
    };
    reset: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PasswordResetRequest"];
            };
        };
        responses: {
            /** @description 바꿈 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description V001 규칙(fieldErrors newPassword) */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A503 쿠키 없음·인증 시간 지남·이미 씀 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    requestCode_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailCodeRequest"];
            };
        };
        responses: {
            /** @description 요청 받음 */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["EmailCodeResponse"];
                };
            };
            /** @description V001 이메일 형식 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A504 메일이 꺼진 환경 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B504 다시 받기 간격 안(details.retryAfterSeconds), B505 1시간 한도 */
            429: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    verifyCode_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailCodeVerifyRequest"];
            };
        };
        responses: {
            /** @description 인증됨 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PasswordResetVerifiedResponse"];
                };
            };
            /** @description V001 형식, B501 코드가 맞지 않음(details.remainingAttempts), B502 만료, B503 여러 번 틀림 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A503 그사이 재설정할 수 없는 계정이 됨 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A504 메일이 꺼진 환경 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    signUp_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["OAuthSignUpRequest"];
            };
        };
        responses: {
            /** @description 가입·로그인 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description V001 닉네임 규칙, A017 약관 미동의·버전 다름, A009 가입 대기 쿠키 없음·만료 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A012 이미 가입된 소셜 계정, A015 이메일 중복, B201 닉네임 태그가 다 참 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    linkPending: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 연동 대기 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SocialLinkPendingResponse"];
                };
            };
            /** @description A009 연동 대기 쿠키 없음·만료 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A015 그사이 연동할 수 없게 됨 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    link: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SocialLinkRequest"];
            };
        };
        responses: {
            /** @description 연동·로그인 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description V001 비밀번호 비어 있음, A009 연동 대기 쿠키 없음·만료 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A006 비밀번호가 틀림, A501 임시 잠금(details.lockedUntil) */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A015 그사이 연동할 수 없게 됨, A012 그사이 다른 회원에 연결됨 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    discardLink: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 지움(쿠키가 없어도 같다) */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    linkVerified: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 연동·로그인 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description A009 연동 대기 쿠키 없음·만료·비밀번호 연동 쿠키·확인을 이미 씀 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A405 접속 차단 정지, A406 읽기 전용 정지(details.until) */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A015 그사이 연동할 수 없게 됨, A012 그사이 다른 회원에 연결됨 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    emailPending: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 이메일 확인 대기 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SocialEmailPendingResponse"];
                };
            };
            /** @description A009 이메일 확인 대기 쿠키 없음·만료 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    requestEmailCode: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 요청 받음 */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["EmailCodeResponse"];
                };
            };
            /** @description A009 이메일 확인 대기 쿠키 없음·만료 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A504 메일이 꺼진 환경 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description B504 다시 받기 간격(details.retryAfterSeconds), B505 1시간 한도 */
            429: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    verifyEmailCode: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SocialEmailCodeVerifyRequest"];
            };
        };
        responses: {
            /** @description 다음 화면 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SocialEmailVerifiedResponse"];
                };
            };
            /** @description V001 코드 모양, B501 코드 틀림(details.remainingAttempts), B502 만료, B503 시도를 다 씀, A009 이메일 확인 대기 쿠키 없음·만료 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A405 그 이메일의 회원이 접속 차단 정지, A406 읽기 전용 정지 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A504 메일이 꺼진 환경 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
            /** @description A015 그 이메일의 회원에 연동할 수 없음 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    logout: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["AuthRefreshRequest"];
            };
        };
        responses: {
            /** @description 로그아웃 성공 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    login: {
        parameters: {
            query?: never;
            header?: {
                /** @description 앱이면 app. 리프레시 토큰을 본문으로 받는다 */
                "X-Client-Type"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AuthLoginRequest"];
            };
        };
        responses: {
            /** @description 로그인 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthRefreshResponse"];
                };
            };
            /** @description A006 아이디 또는 비밀번호가 틀림 */
            401: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    search_1: {
        parameters: {
            query: {
                request: components["schemas"]["UserSearchRequest"];
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseUserAdminResponse"];
                };
            };
        };
    };
    create_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserCreateResponse"];
                };
            };
        };
    };
    current: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserSuspensionResponse"];
                };
            };
        };
    };
    suspend: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserSuspendRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserSuspendResponse"];
                };
            };
        };
    };
    release: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    restore: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["UserRestoreRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserAdminResponse"];
                };
            };
        };
    };
    resetPassword: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TemporaryPasswordResponse"];
                };
            };
        };
    };
    deleteAll: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getRoles: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleResponse"][];
                };
            };
        };
    };
    create_5: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoleCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleResponse"];
                };
            };
        };
    };
    getMembers: {
        parameters: {
            query?: {
                keyword?: string;
                page?: number;
                size?: number;
            };
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseRoleMemberResponse"];
                };
            };
        };
    };
    addMembers: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoleMembersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    removeMembers: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoleMembersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    deleteAll_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoleIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    search_2: {
        parameters: {
            query: {
                request: components["schemas"]["PopupSearchRequest"];
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponsePopupAdminListResponse"];
                };
            };
        };
    };
    create_6: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PopupSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PopupAdminResponse"];
                };
            };
        };
    };
    deleteAll_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PopupIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    search_3: {
        parameters: {
            query: {
                request: components["schemas"]["NoticeSearchRequest"];
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseNoticeAdminListResponse"];
                };
            };
        };
    };
    create_7: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NoticeCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeAdminResponse"];
                };
            };
        };
    };
    publish: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeAdminResponse"];
                };
            };
        };
    };
    deleteAll_3: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NoticeIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getMenus: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MenuTreeResponse"][];
                };
            };
        };
    };
    create_8: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MenuCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MenuTreeResponse"];
                };
            };
        };
    };
    deleteAll_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MenuIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getPage_3: {
        parameters: {
            query: {
                search: components["schemas"]["ForbiddenWordSearchRequest"];
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseForbiddenWordResponse"];
                };
            };
        };
    };
    create_9: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ForbiddenWordSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ForbiddenWordResponse"];
                };
            };
        };
    };
    bulkCreate: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ForbiddenWordBulkRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ForbiddenWordBulkResponse"];
                };
            };
        };
    };
    search_4: {
        parameters: {
            query: {
                request: components["schemas"]["FaqSearchRequest"];
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["FaqAdminListResponse"][];
                };
            };
        };
    };
    create_10: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["FaqSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["FaqAdminResponse"];
                };
            };
        };
    };
    deleteAll_5: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["FaqIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getGroups: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeGroupListResponse"][];
                };
            };
        };
    };
    createGroup: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeGroupCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeGroupListResponse"];
                };
            };
        };
    };
    getCodes: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeListResponse"][];
                };
            };
        };
    };
    createCode: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupCode: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CodeCreateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeListResponse"];
                };
            };
        };
    };
    search_5: {
        parameters: {
            query: {
                request: components["schemas"]["BannerSearchRequest"];
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseBannerAdminListResponse"];
                };
            };
        };
    };
    create_11: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BannerSaveRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["BannerAdminResponse"];
                };
            };
        };
    };
    deleteAll_6: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["BannerIdsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UserGetResponse"];
                };
            };
        };
    };
    mine: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MySuspensionResponse"];
                };
            };
        };
    };
    list_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 연결 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SocialAccountsResponse"];
                };
            };
            /** @description A010 관리자·운영자 */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    myPermissions: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyPermissionResponse"];
                };
            };
        };
    };
    current_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 현재 약관 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TermsResponse"];
                };
            };
        };
    };
    video: {
        parameters: {
            query?: {
                quality?: string;
            };
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": string;
                };
            };
        };
    };
    thumbnail: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": string;
                };
            };
        };
    };
    mine_1: {
        parameters: {
            query?: {
                cursor?: string;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ShortformSliceResponse"];
                };
            };
        };
    };
    show: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": string;
                };
            };
        };
    };
    getAvatars: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AvatarListResponse"];
                };
            };
        };
    };
    me_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyPartyResponse"];
                };
            };
        };
    };
    getInvite: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyInvitePreviewResponse"];
                };
            };
        };
    };
    getParty: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                invitationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PartyDetailResponse"];
                };
            };
        };
    };
    getPage_4: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseNotificationResponse"];
                };
            };
        };
    };
    unreadCount: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UnreadCountResponse"];
                };
            };
        };
    };
    pushPublicKey: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PushPublicKeyResponse"];
                };
            };
        };
    };
    getPage_5: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseNoticeListResponse"];
                };
            };
        };
    };
    get_8: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeResponse"];
                };
            };
        };
    };
    hasNew: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NoticeNewResponse"];
                };
            };
        };
    };
    user: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyMenuResponse"][];
                };
            };
        };
    };
    me_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyMenuResponse"][];
                };
            };
        };
    };
    search_6: {
        parameters: {
            query: {
                nickname: string;
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseMemberSearchResponse"];
                };
            };
        };
    };
    document: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 문서 키 (terms, privacy)
                 * @example privacy
                 */
                document: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 문서 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LegalDocumentResponse"];
                };
            };
            /** @description 없는 문서 (R001) */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LegalDocumentResponse"];
                };
            };
        };
    };
    version: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 문서 키 (terms, privacy)
                 * @example privacy
                 */
                document: string;
                /**
                 * @description 버전 이름
                 * @example draft
                 */
                version: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 버전 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LegalVersionResponse"];
                };
            };
            /** @description 없는 문서나 버전 (R001) */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LegalVersionResponse"];
                };
            };
        };
    };
    get_9: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyInquiryResponse"];
                };
            };
        };
    };
    delete_10: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getMyPage: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseMyInquiryListResponse"];
                };
            };
        };
    };
    me_3: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyGuildsResponse"];
                };
            };
        };
    };
    list_3: {
        parameters: {
            query?: {
                categoryCode?: string | null;
                keyword?: string | null;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["FaqPublicResponse"][];
                };
            };
        };
    };
    categories: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SupportCategoryResponse"][];
                };
            };
        };
    };
    getCodes_1: {
        parameters: {
            query?: {
                includeDisabled?: boolean;
            };
            header?: never;
            path: {
                groupCode: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeListResponse"][];
                };
            };
        };
    };
    get_10: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 운영 이메일 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SupportContactResponse"];
                };
            };
        };
    };
    availability: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 쓸 수 있는지 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["EmailSignupAvailabilityResponse"];
                };
            };
        };
    };
    callback: {
        parameters: {
            query?: {
                code?: string;
                state?: string;
                error?: string;
            };
            header?: never;
            path: {
                provider: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 결과 화면 */
            302: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    authorize: {
        parameters: {
            query?: {
                /** @description login(기본) 또는 link(계정 관리 탭의 연결 시작 POST 뒤, moa 010 US5) */
                mode?: string;
                /** @description 로그인 뒤 돌아갈 같은 사이트 경로 */
                next?: string;
                /** @description moa 022: true면 제공자에 이메일 제공 재동의를 요청한다(네이버 auth_type=reprompt). 다른 제공자는 무시 */
                reprompt?: boolean;
            };
            header?: never;
            path: {
                /**
                 * @description 제공자
                 * @example google
                 */
                provider: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 제공자 인가 화면 또는 로그인 화면 */
            302: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    providers: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 제공자 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["OAuthProvidersResponse"];
                };
            };
        };
    };
    history: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseUserSuspensionHistoryResponse"];
                };
            };
        };
    };
    loginFailure: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LoginFailureResponse"];
                };
            };
        };
    };
    releaseLoginFailure: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    getScreens: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ScreenResponse"][];
                };
            };
        };
    };
    getPermissionTree: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PermissionTreeResponse"];
                };
            };
        };
    };
    getPage_6: {
        parameters: {
            query: {
                search: components["schemas"]["PurgeLogSearchRequest"];
                /** @description 페이지 (0부터) */
                page?: number;
                /** @description 페이지 크기 */
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponsePurgeLogListResponse"];
                };
            };
        };
    };
    exportPurgeLogs: {
        parameters: {
            query: {
                search: components["schemas"]["PurgeLogSearchRequest"];
                /** @description 형식 (xlsx, pdf) */
                format: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 엑셀 또는 PDF 파일 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": string;
                    "application/pdf": string;
                };
            };
        };
    };
    getPermissions: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PermissionResponse"][];
                };
            };
        };
    };
    getPage_7: {
        parameters: {
            query: {
                search: components["schemas"]["LoginHistorySearchRequest"];
                /** @description 페이지 (0부터) */
                page?: number;
                /** @description 페이지 크기 */
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseLoginHistoryListResponse"];
                };
            };
        };
    };
    exportLoginHistories: {
        parameters: {
            query: {
                search: components["schemas"]["LoginHistorySearchRequest"];
                /** @description 형식 (xlsx, pdf) */
                format: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 엑셀 또는 PDF 파일 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": string;
                    "application/pdf": string;
                };
            };
        };
    };
    search_7: {
        parameters: {
            query: {
                request: components["schemas"]["InquirySearchRequest"];
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseInquiryAdminListResponse"];
                };
            };
        };
    };
    get_11: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["InquiryAdminResponse"];
                };
            };
        };
    };
    download: {
        parameters: {
            query: {
                search: components["schemas"]["ForbiddenWordSearchRequest"];
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description txt 파일 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "text/plain;charset=UTF-8": string;
                };
            };
        };
    };
    getTree: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CodeGroupTreeResponse"][];
                };
            };
        };
    };
    getPage_8: {
        parameters: {
            query: {
                search: components["schemas"]["AdminActionHistorySearchRequest"];
                /** @description 페이지 (0부터) */
                page?: number;
                /** @description 페이지 크기 */
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PageResponseAdminActionHistoryListResponse"];
                };
            };
        };
    };
    exportActionHistories: {
        parameters: {
            query: {
                search: components["schemas"]["AdminActionHistorySearchRequest"];
                /** @description 형식 (xlsx, pdf) */
                format: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 엑셀 또는 PDF 파일 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet": string;
                    "application/pdf": string;
                };
            };
        };
    };
    disconnect: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 해제됨 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description A013 유일한 로그인 수단 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ErrorResponse"];
                };
            };
        };
    };
    kick: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                userId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    leave: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    cancel: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    kick_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
                userId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    leave_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    cancel_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    discardTicket: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 지움(쿠키가 없어도 같다) */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
}
