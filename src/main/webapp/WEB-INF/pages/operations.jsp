<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Operations" active="operations">
    <div class="head"><div><h1>${f:t('Operating rooms')}</h1><p>${f:day(day)}</p></div>
        <m:dayPicker page="operations" keep="${keep}" keepName="${not empty planning ? 'plan' : not empty patient ? 'patientId' : ''}" keepValue="${not empty planning ? planning.id : patient.id}"/></div>
    <c:set var="placing" value="${not empty planning or not empty patient}"/>
    <c:if test="${placing}">
        <p class="message note"><c:choose>
            <c:when test="${not empty planning}"><strong><c:out value="${f:t(planning.name)}"/></strong> · <bdi><c:out value="${planning.patient.name}"/></bdi> · <bdi><c:out value="${f:t(planning.doctor.name)}"/></bdi>. </c:when>
            <c:otherwise><strong>${f:t('New operation')}</strong> · <bdi><c:out value="${patient.name}"/></bdi>. </c:otherwise>
        </c:choose>${f:t('Choose a free place on the board, then check the details below it.')}</p>
    </c:if>
    <m:board board="${board}" label="Operating rooms" rooms="true" now="${now}" pick="${placing ? 'operations?day='.concat(day).concat(keep) : ''}" moving="${planning.id}"/>
    <c:if test="${placing}">
        <form method="post" action="operations" class="card" id="plan">
            <input type="hidden" name="action" value="plan">
            <h2>${f:t(empty planning ? 'New operation' : planning.status eq 'REQUESTED' ? 'Choose the time' : 'Change the operation')}</h2>
            <c:if test="${not empty clinic}"><p class="empty">${f:t1('The doctor sees patients on this day from {0}', clinic)}</p></c:if>
            <div class="fields">
                <c:choose>
                    <c:when test="${not empty planning}"><input type="hidden" name="plan" value="${planning.id}"></c:when>
                    <c:otherwise>
                        <input type="hidden" name="patientId" value="${patient.id}">
                        <m:field name="operationName" label="Operation" required="true" max="100"/>
                        <m:choice name="doctorId" label="Doctor" items="${doctors}" required="true"/>
                    </c:otherwise>
                </c:choose>
                <label class="field"><span>${f:t('Day')}</span><input type="date" name="day" value="${day}" min="${firstDate}" max="${lastDate}" required></label>
                <c:set var="at" value="${not empty param.at ? param.at : planning.startsAt.toLocalTime()}"/>
                <label class="field"><span>${f:t('Starts at')}</span><select name="at" required><option value="">${f:t('Choose')}</option>
                    <c:forEach items="${times}" var="time"><option value="${time}"<c:if test="${time eq at}"> selected</c:if>>${f:time(time.atDate(day))}</option></c:forEach></select></label>
                <c:set var="room" value="${not empty param.roomId ? param.roomId : planning.room.id}"/>
                <label class="field"><span>${f:t('Room')}</span><select name="roomId" required><option value="">${f:t('Choose')}</option>
                    <c:forEach items="${rooms}" var="r"><option value="${r.id}"<c:if test="${r.id eq room}"> selected</c:if>><c:out value="${f:t(r.name)}"/></option></c:forEach></select></label>
                <c:set var="minutes" value="${not empty param.minutes ? param.minutes : not empty planning ? planning.minutes : 60}"/>
                <label class="field"><span>${f:t('How long it takes')}</span><select name="minutes">
                    <c:forEach items="${lengths}" var="l"><option value="${l}"<c:if test="${l eq minutes}"> selected</c:if>>${f:length(l)}</option></c:forEach></select></label>
                <m:field name="price" label="Price (EGP)" type="number" value="${planning.price}" required="true"/>
                <c:if test="${empty planning}"><label class="tick"><input type="checkbox" name="urgent" value="yes"<c:if test="${not empty param.urgent}"> checked</c:if>>${f:t('Urgent')}</label></c:if>
                <label class="field wide"><span>${f:t('What the patient has to do before it')}&#32;<small>${f:t('optional')}</small></span><textarea name="instructions" rows="2" maxlength="500" dir="auto"><c:out value="${not empty problem ? param.instructions : planning.instructions}"/></textarea></label>
            </div>
            <div class="actions gap"><button><m:icon name="check"/>${f:t('Save the time')}</button><a class="button quiet" href="operations?day=${day}">${f:t('Leave it')}</a></div>
        </form>
    </c:if>
    <c:if test="${not placing}">
        <p class="change empty">${f:t('To plan an operation that no doctor asked for, open the patient and choose Plan an operation.')}&#32;<a href="patients">${f:t('Find a patient')}</a></p>
    </c:if>
    <div class="columns">
        <c:if test="${not empty requests and not placing}">
            <section class="card"><h2>${f:t('Operations that need a time')}</h2><m:requests/></section>
        </c:if>
        <section class="card">
            <h2>${f:t('Operations on this day')}&#32;<small>${fn:length(operations)}</small></h2>
            <c:choose>
                <c:when test="${empty operations}"><p class="empty">${f:t('No operations on this day.')}</p></c:when>
                <c:otherwise>
                    <ol class="people">
                        <c:forEach items="${operations}" var="o">
                            <li class="tone-${f:tone(o.doctor.id)}" id="o${o.id}"><span class="when">${f:time(o.startsAt)}<small>${f:length(o.minutes)}</small></span>
                                <div><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong> <span class="with"><a href="patient?id=${o.patient.id}"><bdi><c:out value="${o.patient.name}"/></bdi></a> · <bdi><c:out value="${f:t(o.doctor.name)}"/></bdi> · <c:out value="${f:t(o.room.name)}"/></span></div>
                                <div class="end"><c:if test="${o.urgent}"><m:status value="URGENT"/></c:if><m:status value="${o.status}"/></div>
                                <c:if test="${o.status eq 'PLANNED'}"><div class="more actions change"><a class="button quiet small" href="operations?plan=${o.id}&amp;day=${day}">${f:t('Change')}</a>
                                    <form method="post" action="operations" data-confirm="${f:t('Cancel this operation?')}"><input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${o.id}"><input type="hidden" name="day" value="${day}"><button class="quiet danger small">${f:t('Cancel')}</button></form></div></c:if></li>
                        </c:forEach>
                    </ol>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</m:page>
