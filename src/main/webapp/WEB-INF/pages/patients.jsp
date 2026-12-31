<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<m:page title="Patients" active="patients">
    <div class="head"><h1>${f:t('Patients')}</h1></div>
    <form method="get" action="patients" class="search">
        <label><span class="hidden">${f:t('Search')}</span><input type="search" name="q" value="<c:out value="${param.q}"/>" placeholder="${f:t('Name, phone or SSN')}" dir="auto"></label>
        <button class="quiet">${f:t('Search')}</button>
    </form>
    <details class="card" id="form"<c:if test="${not empty editing or not empty problem}"> open</c:if>>
        <summary>${f:t(empty editing ? 'Add a patient' : 'Change this patient')}</summary>
        <form method="post" action="patients" class="fields">
            <input type="hidden" name="action" value="save"><c:if test="${not empty editing}"><input type="hidden" name="id" value="${editing.id}"><input type="hidden" name="edit" value="${editing.id}"></c:if>
            <m:field name="name" label="Full name" value="${editing.name}" required="true" max="100"/>
            <m:field name="ssn" label="SSN" value="${editing.ssn}" max="14" hint="9 to 14 digits"/>
            <m:field name="phone" label="Phone" value="${editing.phone}" max="15"/>
            <m:field name="email" label="Email" type="email" value="${editing.email}" max="150"/>
            <m:choice name="gender" label="Gender" value="${editing.gender}" options="F:Female,M:Male"/>
            <m:field name="birthDate" label="Birth date" type="date" value="${editing.birthDate}"/>
            <m:choice name="maritalStatus" label="Marital status" value="${editing.maritalStatus}" options="Single:Single,Married:Married,Divorced:Divorced,Widowed:Widowed"/>
            <m:choice name="bloodTypeId" label="Blood type" value="${editing.bloodType.id}" items="${bloodTypes}" none="Not known"/>
            <m:field name="address" label="Address" value="${editing.address}" max="300"/>
            <button>${f:t('Save patient')}</button>
        </form>
    </details>
    <c:choose>
        <c:when test="${empty patients}"><p class="empty">${f:t('No patient matches this search.')}</p></c:when>
        <c:otherwise>
            <table class="list">
                <thead><tr><th>${f:t('Name')}</th><th>${f:t('Phone')}</th><th>${f:t('SSN')}</th><th>${f:t('Age')}</th><th>${f:t('Blood')}</th><th><span class="hidden">${f:t('Actions')}</span></th></tr></thead>
                <tbody>
                <c:forEach items="${patients}" var="p">
                    <tr>
                        <td data-label="${f:t('Name')}"><a href="patient?id=${p.id}"><bdi><c:out value="${p.name}"/></bdi></a></td>
                        <td data-label="${f:t('Phone')}"><c:out value="${p.phone}"/></td>
                        <td data-label="${f:t('SSN')}"><c:out value="${p.ssn}" default="${f:t('Not added')}"/></td>
                        <td data-label="${f:t('Age')}">${f:age(p.birthDate)}</td>
                        <td data-label="${f:t('Blood')}"><c:out value="${f:t(p.bloodType.name)}"/></td>
                        <td><div class="row-actions"><a class="button" href="appointments?patientId=${p.id}#book">${f:t('Book')}</a><m:rowActions page="patients" id="${p.id}" what="${p.name}"/></div></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            <c:if test="${fn:length(patients) eq 50}"><p class="empty">${f:t('Showing the first 50. Search to find others.')}</p></c:if>
        </c:otherwise>
    </c:choose>
</m:page>
