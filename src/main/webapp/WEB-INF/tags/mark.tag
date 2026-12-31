<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- The round mark with a person's first letters. A doctor's mark has the colour of the doctor. --%>
<%@ attribute name="name" required="true" %>
<%@ attribute name="doctor" required="false" type="java.lang.Integer" %>
<span class="mark${empty doctor ? '' : ' tone-'.concat(f:tone(doctor))}" aria-hidden="true"><c:out value="${f:initials(name)}"/></span>
