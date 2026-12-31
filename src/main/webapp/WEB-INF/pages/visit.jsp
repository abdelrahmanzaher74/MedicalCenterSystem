<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="${visit.patient.name}" active="schedule">
    <div class="head">
        <div><h1><bdi><c:out value="${patient.name}"/></bdi></h1><p>${f:day(visit.startsAt)}&#32;· ${f:time(visit.startsAt)}<c:if test="${not empty visit.service}">&#32;· <c:out value="${f:t(visit.service.name)}"/></c:if></p></div>
        <div class="actions"><m:status value="${visit.inside ? 'INSIDE' : visit.waiting ? 'WAITING' : visit.status}"/>
            <c:if test="${not empty visit.medicines}"><a class="button quiet" href="visit?id=${visit.id}&amp;print=1"><m:icon name="print"/>${f:t('Print the prescription')}</a></c:if>
            <a class="button quiet" href="patient?id=${patient.id}">${f:t('Whole file')}</a></div>
    </div>
    <dl class="facts card">
        <div><dt>${f:t('Age')}</dt><dd>${empty patient.birthDate ? f:t('Not added') : f:age(patient.birthDate)}</dd></div>
        <div><dt>${f:t('Blood type')}</dt><dd>${empty patient.bloodType ? f:t('Not known') : f:t(patient.bloodType.name)}</dd></div>
        <div><dt>${f:t('Long-term diseases')}</dt><dd><c:forEach items="${patient.diseases}" var="d" varStatus="n">${n.first ? '' : ', '}<c:out value="${f:t(d.name)}"/></c:forEach><c:if test="${empty patient.diseases}">${f:t('None recorded')}</c:if></dd></div>
    </dl>
    <c:choose>
        <c:when test="${canWrite}">
            <form method="post" action="visit" class="card">
                <input type="hidden" name="id" value="${visit.id}">
                <%-- Enter in a field presses the first button of a form, and that must not be a remove button --%>
                <button class="hidden" name="action" value="medicine" tabindex="-1" aria-hidden="true"></button>
                <h2>${f:t('Prescription')}</h2>
                <c:if test="${not empty visit.medicines}">
                    <table class="medicines"><tbody>
                        <c:forEach items="${visit.medicines}" var="d">
                            <tr><th scope="row"><bdi><c:out value="${f:t(d.name)}"/></bdi></th><td><bdi><c:out value="${f:t(d.dose)}"/></bdi></td><td><bdi><c:out value="${f:t(d.howLong)}"/></bdi></td>
                                <td><button class="quiet danger small" name="action" value="remove-${d.id}">${f:t('Remove')}</button></td></tr>
                        </c:forEach>
                    </tbody></table>
                </c:if>
                <div class="fields gap">
                    <label class="field"><span>${f:t('Medicine')}</span><input name="medicineName" maxlength="100" dir="auto" value="<c:out value="${not empty problem ? param.medicineName : ''}"/>"></label>
                    <label class="field"><span>${f:t('How to take it')}</span><input name="dose" maxlength="100" dir="auto" value="<c:out value="${not empty problem ? param.dose : ''}"/>"></label>
                    <label class="field"><span>${f:t('For how long')}&#32;<small>${f:t('optional')}</small></span><input name="howLong" maxlength="50" dir="auto" value="<c:out value="${not empty problem ? param.howLong : ''}"/>"></label>
                    <button class="quiet" name="action" value="medicine"><m:icon name="plus"/>${f:t('Add medicine')}</button>
                </div>
                <label class="field gap"><span>${f:t('Note for the file')}&#32;<small>${f:t('only you and the admin see it')}</small></span><textarea name="note" rows="4" maxlength="1000" dir="auto"><c:out value="${not empty problem ? param.note : visit.note}"/></textarea></label>
                <div class="actions gap">
                    <button name="action" value="DONE"><m:icon name="check"/>${f:t('Save as done')}</button>
                    <button name="action" value="save" class="quiet">${f:t('Save and stay')}</button>
                    <c:if test="${visit.status eq 'BOOKED' and not visit.inside}"><button name="action" value="NO_SHOW" class="quiet danger">${f:t('Did not come')}</button></c:if>
                </div>
            </form>
        </c:when>
        <c:otherwise>
            <p class="message note">${f:t(visit.status eq 'CANCELLED' ? 'This appointment was cancelled' : visit.status eq 'NO_SHOW' ? 'The patient did not come to this visit' : 'You can write here on the day of the visit.')}</p>
            <c:if test="${visit.status eq 'NO_SHOW'}"><form method="post" action="visit" class="actions gap"><input type="hidden" name="id" value="${visit.id}"><button class="quiet" name="action" value="back">${f:t('The patient came after all')}</button></form></c:if>
        </c:otherwise>
    </c:choose>
    <m:askOperation page="visit" id="${visit.id}"/>
</m:page>
