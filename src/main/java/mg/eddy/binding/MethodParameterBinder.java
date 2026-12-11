package mg.eddy.binding;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;

public class MethodParameterBinder {
    public Object[] bind(Method method, Map<String, String[]> requestParameters) {
        return bind(method, requestParameters, null);
    }

    public Object[] bind(Method method, Map<String, String[]> requestParameters, HttpServletRequest request) {
        Parameter[] parameters = method.getParameters();
        Object[] arguments = new Object[parameters.length];

        for (int index = 0; index < parameters.length; index++) {
            Parameter parameter = parameters[index];
            if (parameter.getType() == HttpServletRequest.class) {
                arguments[index] = request;
                continue;
            }
            if (!parameter.isNamePresent()) {
                throw new ParameterBindingException(
                        "Le nom du paramètre Java n'est pas disponible. Compilez avec l'option -parameters.");
            }
            arguments[index] = TypeConverter.supports(parameter.getType())
                    ? bindSimpleParameter(parameter, requestParameters)
                    : bindObject(parameter.getType(), requestParameters);
        }
        return arguments;
    }

    private Object bindSimpleParameter(Parameter parameter, Map<String, String[]> requestParameters) {
        String value = firstValue(requestParameters.get(parameter.getName()));
        if (value == null) {
            throw new ParameterBindingException(
                    "Le paramètre HTTP '" + parameter.getName() + "' est requis.");
        }
        return TypeConverter.convert(value, parameter.getType());
    }

    private Object bindObject(Class<?> objectType, Map<String, String[]> requestParameters) {
        try {
            Object instance = objectType.getDeclaredConstructor().newInstance();
            Class<?> currentType = objectType;
            while (currentType != null && currentType != Object.class) {
                bindFields(instance, currentType, requestParameters);
                currentType = currentType.getSuperclass();
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new ParameterBindingException(
                    "Impossible d'instancier l'objet " + objectType.getSimpleName()
                            + ". Un constructeur sans argument accessible est requis.", e);
        }
    }

    private void bindFields(Object instance, Class<?> objectType, Map<String, String[]> requestParameters)
            throws IllegalAccessException {
        for (Field field : objectType.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers())) {
                continue;
            }
            if (!TypeConverter.supports(field.getType())) {
                throw new ParameterBindingException(
                        "Le champ '" + field.getName() + "' n'est pas un type pris en charge.");
            }

            String value = firstValue(requestParameters.get(field.getName()));
            if (value == null) {
                continue;
            }
            field.setAccessible(true);
            field.set(instance, TypeConverter.convert(value, field.getType()));
        }
    }

    private String firstValue(String[] values) {
        return values == null || values.length == 0 ? null : values[0];
    }
}
