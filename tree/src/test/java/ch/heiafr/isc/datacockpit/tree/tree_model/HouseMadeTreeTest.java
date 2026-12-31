package ch.heiafr.isc.datacockpit.tree.tree_model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Container;
import java.awt.LayoutManager;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import ch.heiafr.isc.datacockpit.tree.gui.AbstractGUIContainer;
import ch.heiafr.isc.datacockpit.tree.gui.BooleanParameterGUIContainer;
import ch.heiafr.isc.datacockpit.tree.gui.ConstructorGUIContainer;
import ch.heiafr.isc.datacockpit.tree.gui.ConstructorPointerGUIContainer;
import ch.heiafr.isc.datacockpit.tree.gui.HouseMadeTree;
import ch.heiafr.isc.datacockpit.tree.gui.LeafNodeGUIContainer;
import ch.heiafr.isc.datacockpit.tree.gui.ParameterGUIContainer;
import ch.heiafr.isc.datacockpit.tree.gui.TypableParameterGUIContainer;

class HouseMadeTreeTest {

	enum Mode { FIRST, SECOND }

	static class Example {
		Example(boolean enabled, int count, Mode mode, int[] numbers, Example[] items) {}
	}

	@Test
	void selectsTheContainerForEachNodeType() throws Exception {
		Constructor<?> constructor = Example.class.getDeclaredConstructors()[0];
		SwingUtilities.invokeAndWait(() -> {
			// Keep class discovery independent of the test runner's classpath.
			ObjectConstructionTreeModel<Example> model = new ObjectConstructionTreeModel<Example>(Example.class, null) {
				@Override
				protected List<Class<?>> getHeritedClasses(Class<?> type) {
					return new ArrayList<>(Collections.singletonList(type));
				}
			};
			HouseMadeTree<Example> tree = new HouseMadeTree<>(model);
			ClassChooseNode root = (ClassChooseNode) model.getRoot();
			ConstructorChooseNode node = new ConstructorChooseNode(constructor, Example.class, model, null, false);
			root.add(node);
			node.setExpanded(true, false);
			((TypableChooseNode) node.getChildAt(1)).add(new LeafChooseNode(7, model));
			root.add(new ConstructorNodeChooserPointer(model, node));
			root.add(new ErrorChooseNode("error", model));

			tree.refresh();
			Container panel = (Container) tree.getViewport().getView();
			assertEquals(Arrays.asList(
					ParameterGUIContainer.class,           // root
					ConstructorGUIContainer.class,
					BooleanParameterGUIContainer.class,
					TypableParameterGUIContainer.class,
					LeafNodeGUIContainer.class,            // count
					ParameterGUIContainer.class,           // enum
					ParameterGUIContainer.class,           // int[]
					TypableParameterGUIContainer.class,    // int element
					ParameterGUIContainer.class,           // Example[]
					ParameterGUIContainer.class,           // Example element
					ConstructorPointerGUIContainer.class,
					LeafNodeGUIContainer.class             // error
			), Arrays.stream(panel.getComponents())
					.filter(AbstractGUIContainer.class::isInstance)
					.map(Object::getClass)
					.collect(Collectors.toList()));
		});
	}

	@Test
	void asksTheNodeForItsContainerOnlyOnACacheMiss() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			ObjectConstructionTreeModel<?> model = new ObjectConstructionTreeModel<>(Class.class, null);
			List<Integer> prefixes = new ArrayList<>();
			ClassChooseNode child = new ClassChooseNode(Class.class, Collections.emptyMap(), model, false) {
				@Override
				public AbstractGUIContainer createGUIContainer(LayoutManager layout, int prefix) {
					prefixes.add(prefix);
					return super.createGUIContainer(layout, prefix);
				}
			};
			((ClassChooseNode) model.getRoot()).add(child);

			HouseMadeTree<?> tree = new HouseMadeTree<>(model);
			tree.refresh();
			assertEquals(Collections.singletonList(1), prefixes);
		});
	}
}
